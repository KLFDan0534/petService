package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.security.SseTokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 语音操作助手的浏览器端点：{@code /api/voice/ws?token=<JWT>}。
 * <p>
 * 每个浏览器连接对应一条 Deepgram 上游连接（{@link DeepgramBridge}），本类只做四件事：
 * 1. 握手时用 {@link SseTokenService} 校验 JWT（浏览器 WebSocket 带不了 Authorization 头，所以走 query）；
 * 2. 浏览器二进制帧（16k PCM）→ 上游；上游二进制帧（24k PCM）→ 浏览器；
 * 3. 上游事件转成浏览器能懂的短 JSON（ready / transcript / user_speaking / agent_thinking / agent_audio_done / error）；
 * 4. 界面函数：上游 FunctionCallRequest → 下发 ui_command 给浏览器 → 浏览器回 ui_result → 桥接应答 Deepgram。
 * <p>
 * 注意：界面动作（读元素、伪点击、撤回）全部在浏览器执行，本类不接触任何业务数据。
 */
@Component
public class VoiceWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(VoiceWebSocketHandler.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final SseTokenService sseTokenService;
    private final String apiKey;
    private final String endpoint;
    /** 会话 id → 上游桥接。 */
    private final Map<String, DeepgramBridge> bridges = new ConcurrentHashMap<>();

    public VoiceWebSocketHandler(SseTokenService sseTokenService,
                                 @Value("${ai.voice.deepgram-key:}") String apiKey,
                                 @Value("${ai.voice.deepgram-endpoint:wss://agent.deepgram.com/v1/agent/converse}") String endpoint) {
        this.sseTokenService = sseTokenService;
        this.apiKey = apiKey;
        this.endpoint = endpoint;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId;
        try {
            userId = sseTokenService.requireUserId(tokenOf(session.getUri()));
        } catch (Exception e) {
            closeQuietly(session, CloseStatus.POLICY_VIOLATION);
            return;
        }
        if (apiKey == null || apiKey.isBlank()) {
            sendError(session, "服务端未配置 DEEPGRAM_API_KEY，语音功能不可用");
            closeQuietly(session, CloseStatus.SERVER_ERROR);
            return;
        }

        DeepgramBridge bridge = new DeepgramBridge(apiKey, endpoint, new DeepgramBridge.Listener() {
            @Override
            public void onReady() {
                send(session, Map.of("type", "ready"));
            }

            @Override
            public void onEvent(String type, JsonNode message) {
                switch (type) {
                    case "ConversationText" -> send(session, Map.of("type", "transcript",
                            "role", message.path("role").asText(""),
                            "content", message.path("content").asText("")));
                    case "UserStartedSpeaking" -> send(session, Map.of("type", "user_speaking"));
                    case "AgentThinking" -> send(session, Map.of("type", "agent_thinking"));
                    case "AgentAudioDone" -> send(session, Map.of("type", "agent_audio_done"));
                    case "Error" -> sendError(session, message.path("description").asText("语音服务错误"));
                    default -> {
                        // 其它事件浏览器不需要
                    }
                }
            }

            @Override
            public void onUiCommand(String id, String name, String arguments) {
                send(session, Map.of("type", "ui_command", "id", id, "name", name, "arguments", arguments));
            }

            @Override
            public void onAudio(byte[] pcm) {
                sendBinary(session, pcm);
            }

            @Override
            public void onError(String message) {
                sendError(session, message);
            }

            @Override
            public void onClosed() {
                closeQuietly(session, CloseStatus.NORMAL);
            }
        });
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
        JsonNode payload;
        try {
            payload = MAPPER.readTree(message.getPayload());
        } catch (Exception e) {
            return;
        }
        // 只接受浏览器执行界面函数后的回执，其它消息忽略
        if ("ui_result".equals(payload.path("type").asText())) {
            bridge.completeFunction(payload.path("id").asText(""), payload.path("content").asText(""));
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        DeepgramBridge bridge = bridges.get(session.getId());
        if (bridge == null) {
            return;
        }
        byte[] pcm = new byte[message.getPayload().remaining()];
        message.getPayload().get(pcm);
        bridge.sendAudio(pcm);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        DeepgramBridge bridge = bridges.remove(session.getId());
        if (bridge != null) {
            bridge.close();
        }
        log.info("语音会话 {} 已关闭：{}", session.getId(), status);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.debug("语音 WebSocket 传输错误：{}", exception.toString());
    }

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

    private static String tokenOf(URI uri) {
        if (uri == null || uri.getQuery() == null) {
            return null;
        }
        for (String pair : uri.getQuery().split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && "token".equals(pair.substring(0, eq))) {
                return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
