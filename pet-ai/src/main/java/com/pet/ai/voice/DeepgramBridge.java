package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 一条 Deepgram Voice Agent 上游连接（每个浏览器语音会话一条）。
 * <p>
 * 职责：
 * 1. 连上后发送 {@link VoiceSettings}（听/想/说模型 + 界面函数清单）；
 * 2. 把浏览器的 16k PCM 音频转给 Deepgram，把 Deepgram 的 24k 播报音频与事件回调出去；
 * 3. 收到 FunctionCallRequest 时把函数调用交给浏览器执行（{@link Listener#onUiCommand}），
 *    等浏览器回结果后发 FunctionCallResponse；10 秒没回就回复超时，避免模型一直等；
 * 4. JDK WebSocket 不允许并发发送，所有出站消息串到一条发送链上（enqueue 加锁，防多线程丢更新）。
 * <p>
 * 不依赖 Spring 上下文，方便单测直接 new 出来连真实 Deepgram。
 */
final class DeepgramBridge implements AutoCloseable {

    /** 桥接事件回调；实现方负责转成浏览器消息，不应在这里做耗时操作。 */
    interface Listener {
        /** 收到 SettingsApplied，会话可以开始说话了。 */
        void onReady();

        /** 需要原样带给浏览器的简单事件（ConversationText / UserStartedSpeaking / AgentThinking / ...）。 */
        void onEvent(String type, JsonNode message);

        /** 模型要执行界面函数，交给浏览器去点。 */
        void onUiCommand(String id, String name, String arguments);

        /** Deepgram 返回的一段 24k PCM 播报音频。 */
        void onAudio(byte[] pcm);

        /** 错误提示，最终应展示给用户。 */
        void onError(String message);

        /** 上游连接关闭（主动关闭不触发）。 */
        void onClosed();
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Logger log = LoggerFactory.getLogger(DeepgramBridge.class);
    /**
     * 连续 context 的最小间隔：间隔小于它时只保留最新一条，延迟合并发送。
     * <p>
     * 实测一次 UpdateThink 从发出到 Deepgram 回 ThinkUpdated 要 1.1~1.8 秒，且要把约 12KB 的
     * 「提示词 + 8 个函数」重发一遍；推送太密既占满上行带宽，又会把同一时段要上传的麦克风音频
     * 挤在后面，听感就是"卡、慢"。所以压到最多约 1 秒 1 次，并始终只发最新一条。
     */
    private static final long CONTEXT_MIN_INTERVAL_MS = 1200;
    private static final long DEFAULT_UI_TIMEOUT_MS = 10_000;
    /** 上游单条文本/二进制消息的最大累积量：防止异常连接把内存撑爆。 */
    private static final int MAX_TEXT_CHARS = 256 * 1024;
    private static final int MAX_BINARY_BYTES = 1024 * 1024;

    private final String apiKey;
    private final String endpoint;
    private final Listener listener;
    private final long uiTimeoutMs;
    /** 只属于这条语音上游连接的 HTTP 客户端（可带独立代理，不影响项目其它请求）。 */
    private final HttpClient http;
    /** FunctionCallRequest 的 id → 函数名，浏览器回结果时用它组装 FunctionCallResponse。 */
    private final Map<String, String> pending = new ConcurrentHashMap<>();

    private volatile WebSocket upstream;
    private volatile boolean closed;
    /** SettingsApplied 之后才允许发 UpdateThink / InjectUserMessage。 */
    private volatile boolean ready;
    /** 最新待发送的界面上下文（上游未就绪时先存着，就绪后立刻补发；连续推送时只保留最新一条）。 */
    private volatile String pendingContext;
    private boolean contextFlushScheduled;
    private long lastContextSentAt;
    /** 出站消息串行链：JDK WebSocket 同一时刻只允许一个发送未完成。 */
    private CompletableFuture<Void> sendChain = CompletableFuture.completedFuture(null);
    private final StringBuilder textBuffer = new StringBuilder();
    private final ByteArrayOutputStream binaryBuffer = new ByteArrayOutputStream();

    DeepgramBridge(String apiKey, String endpoint, Listener listener) {
        this(apiKey, endpoint, listener, DEFAULT_UI_TIMEOUT_MS, null, 0);
    }

    /** 可指定语音上游专用代理（proxyHost 为空或端口 <= 0 时直连）。 */
    DeepgramBridge(String apiKey, String endpoint, Listener listener, String proxyHost, int proxyPort) {
        this(apiKey, endpoint, listener, DEFAULT_UI_TIMEOUT_MS, proxyHost, proxyPort);
    }

    /** 测试用：可自定义界面动作超时（毫秒）。 */
    DeepgramBridge(String apiKey, String endpoint, Listener listener, long uiTimeoutMs) {
        this(apiKey, endpoint, listener, uiTimeoutMs, null, 0);
    }

    DeepgramBridge(String apiKey, String endpoint, Listener listener, long uiTimeoutMs, String proxyHost, int proxyPort) {
        this.apiKey = apiKey;
        this.endpoint = endpoint;
        this.listener = listener;
        this.uiTimeoutMs = uiTimeoutMs;
        this.http = buildHttpClient(proxyHost, proxyPort);
    }

    /**
     * 构造连接上游用的 HttpClient。只有这里配了代理，别的模块（普通 HTTP 接口、SSE 等）不受影响。
     * 注意：JDK HttpClient 不会自动读取 HTTPS_PROXY 环境变量，必须显式传 ProxySelector 才会走代理。
     */
    static HttpClient buildHttpClient(String proxyHost, int proxyPort) {
        HttpClient.Builder builder = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10));
        if (proxyHost != null && !proxyHost.isBlank() && proxyPort > 0) {
            builder.proxy(ProxySelector.of(new InetSocketAddress(proxyHost.trim(), proxyPort)));
        }
        return builder.build();
    }

    void connect() {
        try {
            http.newWebSocketBuilder()
                    .header("Authorization", "Token " + apiKey)
                    .buildAsync(URI.create(endpoint), new UpstreamListener())
                    .whenComplete((ws, error) -> {
                        if (error != null) {
                            fail("连接语音服务失败：" + rootMessage(error));
                            return;
                        }
                        if (closed) {
                            // 握手期间浏览器已经关掉会话：迟到连上的上游必须立刻断开，否则白占 Deepgram 会话与计费
                            try {
                                ws.abort();
                            } catch (Exception ignored) {
                                // 已经关闭
                            }
                            return;
                        }
                        upstream = ws;
                        enqueue(() -> ws.sendText(VoiceSettings.json(), true));
                    });
        } catch (Exception e) {
            fail("连接语音服务失败：" + rootMessage(e));
        }
    }

    /** 浏览器采集的 16k linear16 PCM。 */
    void sendAudio(byte[] pcm) {
        if (closed || pcm == null || pcm.length == 0) {
            return;
        }
        WebSocket ws = upstream;
        if (ws == null) {
            return;
        }
        enqueue(() -> ws.sendBinary(ByteBuffer.wrap(pcm), true));
    }

    /** 浏览器执行完界面函数，把口语化结果回给模型。 */
    void completeFunction(String id, String content) {
        String name = pending.remove(id);
        if (name != null) {
            reply(id, name, content);
        }
    }

    /**
     * 把用户在输入框里打的字当成一轮用户发言注入对话（Deepgram Voice Agent 的 InjectUserMessage）。
     * 语音会话开着的时候也能用：Deepgram 会像听到这句话一样走完 识别→思考→调用函数→播报 全流程。
     */
    void injectUserMessage(String text) {
        if (closed || text == null || text.isBlank()) {
            return;
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("type", "InjectUserMessage");
        node.put("content", text.trim());
        String json = node.toString();
        WebSocket ws = upstream;
        if (ws != null) {
            enqueue(() -> ws.sendText(json, true));
        }
    }

    /**
     * 浏览器同步的当前界面上下文（路径/标题/弹窗/文字摘要）。
     * 用 Deepgram 的 UpdateThink 整段替换 Think 配置：基提示词 + 最新上下文 + 函数清单，
     * 旧页面的上下文不会残留（UpdatePrompt 是追加，会越堆越多）。
     * <p>
     * 限频合并：上游未就绪时只缓存最新一条；就绪后第一条立即发，300ms 内的连续推送只保留最新一条、延迟合并发送，
     * 避免脚本刷 context 把串行发送链堵满（音频与函数应答都在同一条链上）。
     */
    synchronized void updateContext(String context) {
        if (closed || context == null || context.isBlank()) {
            return;
        }
        pendingContext = context.strip();
        if (!ready || upstream == null) {
            return; // 等 SettingsApplied 后 flushContextNow 补发
        }
        long now = System.currentTimeMillis();
        if (now - lastContextSentAt >= CONTEXT_MIN_INTERVAL_MS) {
            flushContextNow();
        } else if (!contextFlushScheduled) {
            contextFlushScheduled = true;
            long delay = Math.max(20, CONTEXT_MIN_INTERVAL_MS - (now - lastContextSentAt));
            CompletableFuture.delayedExecutor(delay, TimeUnit.MILLISECONDS).execute(this::flushContextNow);
        }
    }

    /** 把最新待发上下文通过 UpdateThink 发出去；上游未就绪时保留 pendingContext 等下次再发。 */
    private synchronized void flushContextNow() {
        contextFlushScheduled = false;
        String context = pendingContext;
        if (closed || context == null) {
            return;
        }
        WebSocket ws = upstream;
        if (!ready || ws == null) {
            return; // 保留 pendingContext，SettingsApplied 时再补发
        }
        pendingContext = null;
        lastContextSentAt = System.currentTimeMillis();
        String json = VoiceSettings.updateThinkJson(context);
        enqueue(() -> ws.sendText(json, true));
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        pending.clear(); ready = false; pendingContext = null;
        WebSocket ws = upstream;
        upstream = null;
        if (ws == null) {
            return;
        }
        try {
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
        } catch (Exception ignored) {
            try {
                ws.abort();
            } catch (Exception ignoredToo) {
                // 连接已经坏了，忽略
            }
        }
    }

    // ─────────────────────────── 上游消息 ───────────────────────────

    private void handleUpstreamText(String text) {
        JsonNode message;
        try {
            message = MAPPER.readTree(text);
        } catch (Exception e) {
            return;
        }
        String type = message.path("type").asText("");
        switch (type) {
            case "SettingsApplied" -> {
                ready = true;
                listener.onReady();
                // 上游就绪前浏览器已经推过上下文（或恰好这一瞬间到达）：立刻补发，保证第一轮回答就能看到当前页面
                flushContextNow();
            }
            case "FunctionCallRequest" -> handleFunctionRequest(message);
            case "FunctionCallCancelled" -> {
                String id = message.path("id").asText("");
                if (id.isEmpty()) {
                    pending.clear();
                } else {
                    pending.remove(id);
                }
                listener.onEvent(type, message);
            }
            case "Warning" -> {
                log.warn("Deepgram 警告：{}", message.path("description").asText(""));
                listener.onEvent(type, message);
            }
            case "ConversationText", "UserStartedSpeaking", "AgentThinking", "AgentAudioDone", "Error", "ThinkUpdated" ->
                    listener.onEvent(type, message);
            default -> {
                // Welcome / History / LatencyReport 等事件前端不用感知
            }
        }
    }

    private void handleFunctionRequest(JsonNode message) {
        for (JsonNode fn : message.path("functions")) {
            String id = fn.path("id").asText("");
            String name = fn.path("name").asText("");
            // arguments 正常是 JSON 字符串；个别实现会直接给对象，缺省给 {}
            JsonNode argsNode = fn.path("arguments");
            String arguments = argsNode.isTextual() ? argsNode.asText()
                    : (argsNode.isMissingNode() || argsNode.isNull() ? "{}" : argsNode.toString());
            if (id.isEmpty() || !VoiceSettings.UI_FUNCTIONS.contains(name)) {
                if (!id.isEmpty()) {
                    reply(id, name, "不支持的操作：" + name);
                }
                continue;
            }
            if (pending.putIfAbsent(id, name) != null) {
                continue;
            }
            listener.onUiCommand(id, name, arguments);
            // 浏览器可能来不及回（页面卡住/被关闭），超时后回复一句失败，避免模型原地等待
            long timeoutMs = uiTimeoutMs;
            CompletableFuture.delayedExecutor(timeoutMs, TimeUnit.MILLISECONDS).execute(() -> {
                if (pending.remove(id) != null) {
                    reply(id, name, "界面操作超时，结果未知。请核对当前状态，禁止重复提交。");
                }
            });
        }
    }

    private void reply(String id, String name, String content) {
        if (closed) {
            return;
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("type", "FunctionCallResponse");
        node.put("id", id);
        node.put("name", name);
        node.put("content", content);
        String json = node.toString();
        WebSocket ws = upstream;
        if (ws != null) {
            enqueue(() -> ws.sendText(json, true));
        }
    }

    /**
     * 把一次发送挂到串行链尾部。
     * 加锁是必须的：音频（Tomcat 线程）、函数应答（JDK 上游回调线程 / 超时线程）会同时进来，
     * 不加锁的读-改-写会互相覆盖，导致有的发送永远不执行、或同一 JDK WebSocket 并发发送。
     */
    private synchronized void enqueue(Supplier<CompletableFuture<WebSocket>> operation) {
        sendChain = sendChain.handle((value, error) -> (Void) null).thenCompose(value -> {
            try {
                return operation.get().thenApply(result -> (Void) null);
            } catch (Exception e) {
                log.warn("语音上游发送失败：{}", e.toString());
                return CompletableFuture.completedFuture(null);
            }
        });
    }

    private void fail(String message) {
        if (closed) {
            return;
        }
        closed = true;
        pending.clear(); ready = false; pendingContext = null;
        upstream = null;
        listener.onError(message);
        listener.onClosed();
    }

    /** 上游消息超限时主动断开，避免异常连接把内存撑爆。 */
    private void abortUpstream(String reason) {
        if (closed) {
            return;
        }
        closed = true;
        pending.clear(); ready = false; pendingContext = null;
        WebSocket ws = upstream;
        upstream = null;
        if (ws != null) {
            try {
                ws.abort();
            } catch (Exception ignored) {
                // 已经关闭
            }
        }
        listener.onError("语音服务异常：" + reason);
        listener.onClosed();
    }

    private static String rootMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }

    // ─────────────────────────── 上游 WebSocket 监听 ───────────────────────────

    private final class UpstreamListener implements WebSocket.Listener {

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletableFuture<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            if (closed) {
                return null;
            }
            textBuffer.append(data);
            if (last) {
                String text = textBuffer.toString();
                textBuffer.setLength(0);
                handleUpstreamText(text);
            } else if (textBuffer.length() > MAX_TEXT_CHARS) {
                textBuffer.setLength(0);
                abortUpstream("文本消息过大");
            }
            if (!closed) {
                webSocket.request(1);
            }
            return null;
        }

        @Override
        public CompletableFuture<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
            if (closed) {
                return null;
            }
            byte[] chunk = new byte[data.remaining()];
            data.get(chunk);
            if (binaryBuffer.size() + chunk.length > MAX_BINARY_BYTES) {
                binaryBuffer.reset();
                abortUpstream("音频消息过大");
            } else {
                binaryBuffer.write(chunk, 0, chunk.length);
                if (last) {
                    byte[] pcm = binaryBuffer.toByteArray();
                    binaryBuffer.reset();
                    listener.onAudio(pcm);
                }
            }
            if (!closed) {
                webSocket.request(1);
            }
            return null;
        }

        @Override
        public CompletableFuture<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            if (!closed) {
                closed = true;
                pending.clear(); ready = false; pendingContext = null;
                upstream = null;
                listener.onClosed();
            }
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            if (!closed) {
                closed = true;
                pending.clear(); ready = false; pendingContext = null;
                upstream = null;
                listener.onError("语音服务连接中断：" + rootMessage(error));
                listener.onClosed();
            }
        }
    }
}
