package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 语音操作助手的浏览器端点：{@code /api/voice/ws?token=<JWT>}。
 * <p>
 * 每个浏览器连接对应一条 Deepgram 上游连接（{@link DeepgramBridge}），本类只做五件事：
 * 1. 握手鉴权由 {@link VoiceHandshakeInterceptor} 在升级前完成，这里从会话属性取 userId（拿不到就直接关）；
 * 2. 每个用户同时在线的语音会话数受 {@link VoiceSessionLimiter} 限制（所有会话共用一把 Deepgram Key）；
 * 3. 浏览器二进制帧（16k PCM）→ 上游；上游二进制帧（24k PCM）→ 浏览器；
 * 4. 上游事件转成浏览器能懂的短 JSON（ready / transcript / user_speaking / agent_thinking / agent_audio_done / error）；
 * 5. 界面函数：上游 FunctionCallRequest → 下发 ui_command 给浏览器 → 浏览器回 ui_result → 桥接应答 Deepgram。
 * <p>
 * 发送侧用 {@link ConcurrentWebSocketSessionDecorator} 包一层：浏览器很慢或假死时，发送超时/超缓冲会抛异常，
 * 被这里捕获后关闭会话并回收上游，不会无限占住 Deepgram 回调线程。
 * <p>
 * 注意：界面动作（读元素、伪点击、撤回）全部在浏览器执行，本类不接触任何业务数据。
 */
@Component
public class VoiceWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(VoiceWebSocketHandler.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 单个浏览器音频帧的最大字节数（16k/16bit 的 20ms 音频约 640 字节，64KB 已非常宽裕）。 */
    private static final int MAX_AUDIO_FRAME_BYTES = 64 * 1024;
    /** 单条浏览器文本消息的最大字符数（正常 ui_result / user_text / context 都远小于它）；超过直接丢弃。 */
    private static final int MAX_TEXT_FRAME_CHARS = 32 * 1024;
    /** 输入框文字一次最多注入多少字（正常一句话不超过 100 字，500 已很宽裕）。 */
    private static final int MAX_USER_TEXT_CHARS = 500;
    /** 向浏览器发送的时间上限与缓冲上限：慢了就判会话不可靠。 */
    private static final int SEND_TIME_LIMIT_MS = 5000;
    private static final int SEND_BUFFER_SIZE_LIMIT = 512 * 1024;
    /** 会话属性：是否成功占用了一个并发名额（释放时据此配对）。 */
    private static final String ATTR_COUNTED = "voiceCounted";
    private static final Set<String> TRACE_EVENTS = Set.of(
            "turn", "interpreting", "transcript", "no_action", "local_start", "model_start", "interrupted",
            "await_confirmation", "blocked", "invalid_target", "ambiguous", "error", "unknown", "returned");

    private final String apiKey;
    private final String endpoint;
    private final String proxyHost;
    private final int proxyPort;
    private final VoiceSessionLimiter limiter;
    /** 会话 id → 上游桥接。 */
    private final Map<String, DeepgramBridge> bridges = new ConcurrentHashMap<>();

    public VoiceWebSocketHandler(@Value("${ai.voice.deepgram-key:}") String apiKey,
                                 @Value("${ai.voice.deepgram-endpoint:wss://agent.deepgram.com/v1/agent/converse}") String endpoint,
                                 @Value("${ai.voice.max-sessions-per-user:2}") int maxSessionsPerUser,
                                 @Value("${ai.voice.proxy-host:}") String proxyHost,
                                 @Value("${ai.voice.proxy-port:0}") int proxyPort) {
        this.apiKey = apiKey;
        this.endpoint = endpoint;
        this.proxyHost = proxyHost;
        this.proxyPort = proxyPort;
        this.limiter = new VoiceSessionLimiter(Math.max(1, maxSessionsPerUser));
        if (proxyHost != null && !proxyHost.isBlank() && proxyPort <= 0) {
            log.warn("ai.voice.proxy-host={} 但 ai.voice.proxy-port={}，语音上游将直连（请同时配置端口）", proxyHost, proxyPort);
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(VoiceHandshakeInterceptor.ATTR_USER_ID);
        if (userId == null) {
            // 防御：正常情况下拦截器已经校验并把 userId 放进会话属性
            closeQuietly(session, CloseStatus.POLICY_VIOLATION);
            return;
        }
        if (apiKey == null || apiKey.isBlank()) {
            sendError(session, "服务端未配置 DEEPGRAM_API_KEY，语音功能不可用");
            closeQuietly(session, CloseStatus.SERVER_ERROR);
            return;
        }
        if (!limiter.tryAcquire(userId)) {
            sendError(session, "语音会话数量已达上限，请先停止其它页面上的语音对话");
            closeQuietly(session, CloseStatus.POLICY_VIOLATION);
            return;
        }
        session.getAttributes().put(ATTR_COUNTED, Boolean.TRUE);
        WebSocketSession out = new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, SEND_BUFFER_SIZE_LIMIT);

        DeepgramBridge bridge = new DeepgramBridge(apiKey, endpoint, new DeepgramBridge.Listener() {
            @Override
            public void onReady() {
                send(out, Map.of("type", "ready"));
            }

            @Override
            public void onEvent(String type, JsonNode message) {
                switch (type) {
                    case "ConversationText" -> send(out, Map.of("type", "transcript",
                            "role", message.path("role").asText(""),
                            "content", message.path("content").asText("")));
                    case "UserStartedSpeaking" -> send(out, Map.of("type", "user_speaking"));
                    case "FunctionCallCancelled" -> send(out, Map.of("type", "ui_cancel", "id", message.path("id").asText("")));
                    case "AgentThinking" -> send(out, Map.of("type", "agent_thinking"));
                    case "AgentAudioDone" -> send(out, Map.of("type", "agent_audio_done"));
                    case "Error" -> sendError(out, message.path("description").asText("语音服务错误"));
                    default -> {
                        // 其它事件浏览器不需要
                    }
                }
            }

            @Override
            public void onUiCommand(String id, String name, String arguments) {
                send(out, Map.of("type", "ui_command", "id", id, "name", name, "arguments", arguments));
            }

            @Override
            public void onAudio(byte[] pcm) {
                sendBinary(out, pcm);
            }

            @Override
            public void onError(String message) {
                sendError(out, message);
            }

            @Override
            public void onClosed() {
                closeQuietly(out, CloseStatus.NORMAL);
            }
        }, proxyHost, proxyPort);
        bridges.put(session.getId(), bridge);
        bridge.connect();
        log.info("语音会话 {} 已建立，用户 {}", session.getId(), userId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        DeepgramBridge bridge = bridges.get(session.getId());
        if (bridge == null) {
            return;
        }
        if (message.getPayloadLength() > MAX_TEXT_FRAME_CHARS) {
            return; // 超大文本帧直接丢弃（正常消息远小于此上限）
        }
        JsonNode payload;
        try {
            payload = MAPPER.readTree(message.getPayload());
        } catch (Exception e) {
            return;
        }
        // 浏览器发来的文本消息：界面函数回执 ui_result、输入框打的字 user_text、当前界面上下文 context
        String type = payload.path("type").asText("");
        if ("voice_trace".equals(type)) {
            String event = payload.path("event_wsh").asText("");
            String tool = payload.path("tool_wsh").asText("");
            if (!TRACE_EVENTS.contains(event) || !(tool.isEmpty() || VoiceSettings.UI_FUNCTIONS.contains(tool))) return;
            int turn = payload.path("turn_wsh").asInt(-1);
            int elapsed = payload.path("elapsed_ms_wsh").asInt(-1);
            int count = payload.path("count_wsh").asInt(-1);
            if (turn < 0 || turn > 100000 || elapsed < 0 || elapsed > 3600000 || count < 0 || count > 10000) return;
            log.info("voice_action session={} turn={} tool={} event={} elapsed_ms={} count={}",
                    session.getId(), turn, tool, event, elapsed, count);
        } else if ("ui_result".equals(type)) {
            bridge.completeFunction(payload.path("id").asText(""), payload.path("content").asText(""));
        } else if ("user_text".equals(type)) {
            String text = payload.path("text").asText("").trim();
            if (!text.isEmpty()) {
                if (text.length() > MAX_USER_TEXT_CHARS) {
                    text = text.substring(0, MAX_USER_TEXT_CHARS);
                }
                bridge.injectUserMessage(text);
            }
        } else if ("context".equals(type)) {
            // 截断与清洗统一在 VoiceSettings.sanitizeContext 里做（按码点截断，避免劈开 emoji），这里只判空
            String context = payload.path("text").asText("");
            if (!context.isBlank()) {
                bridge.updateContext(context);
            }
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        DeepgramBridge bridge = bridges.get(session.getId());
        if (bridge == null) {
            return;
        }
        int length = message.getPayload().remaining();
        if (length <= 0 || length > MAX_AUDIO_FRAME_BYTES) {
            return; // 空帧或超大帧直接丢弃，避免被放大转发到上游
        }
        byte[] pcm = new byte[length];
        message.getPayload().get(pcm);
        bridge.sendAudio(pcm);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        DeepgramBridge bridge = bridges.remove(session.getId());
        if (bridge != null) {
            bridge.close();
        }
        Long userId = (Long) session.getAttributes().get(VoiceHandshakeInterceptor.ATTR_USER_ID);
        if (userId != null && Boolean.TRUE.equals(session.getAttributes().remove(ATTR_COUNTED))) {
            limiter.release(userId);
        }
        log.info("语音会话 {} 已关闭：{}", session.getId(), status);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.debug("语音 WebSocket 传输错误：{}", exception.toString());
    }

    /** 发一条 JSON 文本事件；发送失败/超时说明浏览器连接不可靠，直接关闭会话回收上游。 */
    private void send(WebSocketSession session, Map<String, ?> payload) {
        try {
            String json = MAPPER.writeValueAsString(payload);
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (Exception e) {
            log.debug("语音事件发送失败：{}", e.toString());
            closeQuietly(session, CloseStatus.SESSION_NOT_RELIABLE);
        }
    }

    private void sendBinary(WebSocketSession session, byte[] pcm) {
        try {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new BinaryMessage(pcm));
                }
            }
        } catch (Exception e) {
            log.debug("语音音频发送失败：{}", e.toString());
            closeQuietly(session, CloseStatus.SESSION_NOT_RELIABLE);
        }
    }

    private void sendError(WebSocketSession session, String message) {
        send(session, Map.of("type", "error", "message", message == null ? "语音服务错误" : message));
    }

    private void closeQuietly(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) {
                session.close(status);
            }
        } catch (Exception ignored) {
            // 已经关闭
        }
    }
}
