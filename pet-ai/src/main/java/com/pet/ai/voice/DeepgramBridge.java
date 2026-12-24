package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.ByteArrayOutputStream;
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
 *    等浏览器回结果后发 FunctionCallResponse；6 秒没回就回复超时，避免模型一直等；
 * 4. JDK WebSocket 不允许并发发送，所有出站消息串到一条发送链上。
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
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    /** 浏览器执行界面动作的最长等待时间，超时后告诉模型"没做成"，让它可以重新说。 */
    private static final int UI_TIMEOUT_SECONDS = 6;

    private final String apiKey;
    private final String endpoint;
    private final Listener listener;
    /** FunctionCallRequest 的 id → 函数名，浏览器回结果时用它组装 FunctionCallResponse。 */
    private final Map<String, String> pending = new ConcurrentHashMap<>();

    private volatile WebSocket upstream;
    private volatile boolean closed;
    /** 出站消息串行链：JDK WebSocket 同一时刻只允许一个发送未完成。 */
    private CompletableFuture<Void> sendChain = CompletableFuture.completedFuture(null);
    private final StringBuilder textBuffer = new StringBuilder();
    private final ByteArrayOutputStream binaryBuffer = new ByteArrayOutputStream();

    DeepgramBridge(String apiKey, String endpoint, Listener listener) {
        this.apiKey = apiKey;
        this.endpoint = endpoint;
        this.listener = listener;
    }

    void connect() {
        try {
            HTTP.newWebSocketBuilder()
                    .header("Authorization", "Token " + apiKey)
                    .buildAsync(URI.create(endpoint), new UpstreamListener())
                    .whenComplete((ws, error) -> {
                        if (error != null) {
                            fail("连接语音服务失败：" + rootMessage(error));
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

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        pending.clear();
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
            case "SettingsApplied" -> listener.onReady();
            case "FunctionCallRequest" -> handleFunctionRequest(message);
            case "ConversationText", "UserStartedSpeaking", "AgentThinking", "AgentAudioDone", "Error" ->
                    listener.onEvent(type, message);
            default -> {
                // Welcome / InjectionRefused 等事件前端不用感知
            }
        }
    }

    private void handleFunctionRequest(JsonNode message) {
        for (JsonNode fn : message.path("functions")) {
            String id = fn.path("id").asText("");
            String name = fn.path("name").asText("");
            String arguments = fn.path("arguments").asText("{}");
            if (id.isEmpty() || !VoiceSettings.UI_FUNCTIONS.contains(name)) {
                if (!id.isEmpty()) {
                    reply(id, name, "不支持的操作：" + name);
                }
                continue;
            }
            pending.put(id, name);
            listener.onUiCommand(id, name, arguments);
            // 浏览器可能来不及回（页面卡住/被关闭），超时后回复一句失败，避免模型原地等待
            CompletableFuture.delayedExecutor(UI_TIMEOUT_SECONDS, TimeUnit.SECONDS).execute(() -> {
                if (pending.remove(id) != null) {
                    reply(id, name, "界面操作超时，没有完成。");
                }
            });
        }
    }

    private void reply(String id, String name, String content) {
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

    private void enqueue(Supplier<CompletableFuture<WebSocket>> operation) {
        sendChain = sendChain.handle((value, error) -> (Void) null).thenCompose(value -> {
            try {
                return operation.get().thenApply(result -> (Void) null);
            } catch (Exception e) {
                return CompletableFuture.completedFuture(null);
            }
        });
    }

    private void fail(String message) {
        if (closed) {
            return;
        }
        closed = true;
        listener.onError(message);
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
            textBuffer.append(data);
            if (last) {
                String text = textBuffer.toString();
                textBuffer.setLength(0);
                handleUpstreamText(text);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletableFuture<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
            byte[] chunk = new byte[data.remaining()];
            data.get(chunk);
            binaryBuffer.write(chunk, 0, chunk.length);
            if (last) {
                byte[] pcm = binaryBuffer.toByteArray();
                binaryBuffer.reset();
                if (!closed) {
                    listener.onAudio(pcm);
                }
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletableFuture<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            if (!closed) {
                closed = true;
                listener.onClosed();
            }
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            if (!closed) {
                closed = true;
                listener.onError("语音服务连接中断：" + rootMessage(error));
                listener.onClosed();
            }
        }
    }
}
