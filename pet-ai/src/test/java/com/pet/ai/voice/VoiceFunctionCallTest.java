package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 不连网的桥接逻辑测试：用一个"假上游 WebSocket"（动态代理）替换真实 Deepgram 连接，
 * 覆盖曾经出过问题的三条路径 —— 并发发送丢更新、FunctionCallRequest 往返、超时兜底。
 */
class VoiceFunctionCallTest {

    /** 记录发送内容，并检测是否能被并发调用（模拟 JDK WebSocket：上一发送未完成又发就判冲突）。 */
    static final class FakeSocket {
        final List<String> texts = Collections.synchronizedList(new ArrayList<>());
        final List<byte[]> binaries = Collections.synchronizedList(new ArrayList<>());
        final AtomicInteger conflicts = new AtomicInteger();
        private final AtomicReference<CompletableFuture<?>> last = new AtomicReference<>();
        final WebSocket proxy = (WebSocket) Proxy.newProxyInstance(
                WebSocket.class.getClassLoader(), new Class<?>[]{WebSocket.class},
                (p, method, args) -> {
                    switch (method.getName()) {
                        case "sendText":
                        case "sendBinary": {
                            CompletableFuture<?> prev = last.get();
                            if (prev != null && !prev.isDone()) {
                                conflicts.incrementAndGet();
                            }
                            if ("sendText".equals(method.getName())) {
                                texts.add(String.valueOf(args[0]));
                            } else {
                                ByteBuffer buffer = (ByteBuffer) args[0];
                                byte[] copy = new byte[buffer.remaining()];
                                buffer.get(copy);
                                binaries.add(copy);
                            }
                            CompletableFuture<Void> next = CompletableFuture.runAsync(() -> {
                            }, CompletableFuture.delayedExecutor(1, TimeUnit.MILLISECONDS));
                            last.set(next);
                            return next.thenApply(x -> p);
                        }
                        case "sendClose":
                        case "sendPing":
                        case "sendPong":
                            return CompletableFuture.completedFuture(null);
                        case "isInputClosed":
                        case "isOutputClosed":
                            return false;
                        case "toString":
                            return "FakeSocket";
                        case "hashCode":
                            return System.identityHashCode(p);
                        case "equals":
                            return p == args[0];
                        default:
                            return null; // request / abort
                    }
                });
    }

    static final class RecordingListener implements DeepgramBridge.Listener {
        final List<String> uiCommands = Collections.synchronizedList(new ArrayList<>());
        final List<String> errors = Collections.synchronizedList(new ArrayList<>());
        volatile boolean ready;

        @Override
        public void onReady() {
            ready = true;
        }

        @Override
        public void onEvent(String type, JsonNode message) {
            // 本测试不关心
        }

        @Override
        public void onUiCommand(String id, String name, String arguments) {
            uiCommands.add(id + "|" + name + "|" + arguments);
        }

        @Override
        public void onAudio(byte[] pcm) {
            // 本测试不关心
        }

        @Override
        public void onError(String message) {
            errors.add(message);
        }

        @Override
        public void onClosed() {
            // 本测试不关心
        }
    }

    private static void attachUpstream(DeepgramBridge bridge, WebSocket socket) throws Exception {
        Field field = DeepgramBridge.class.getDeclaredField("upstream");
        field.setAccessible(true);
        field.set(bridge, socket);
    }

    private static void handleUpstreamText(DeepgramBridge bridge, String json) throws Exception {
        Method method = DeepgramBridge.class.getDeclaredMethod("handleUpstreamText", String.class);
        method.setAccessible(true);
        method.invoke(bridge, json);
    }

    private static void waitUntil(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(10);
        }
        assertTrue(condition.getAsBoolean(), "等待超时：" + timeoutMs + "ms");
    }

    @Test
    void concurrentAudioFramesAreSerializedWithoutLoss() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener);
        attachUpstream(bridge, fake.proxy);

        int senders = 16;
        int perSender = 6;
        ExecutorService pool = Executors.newFixedThreadPool(senders);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(senders * perSender);
        for (int i = 0; i < senders * perSender; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    bridge.sendAudio(new byte[]{1, 2, 3, 4});
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS), "并发发送线程未按时结束");
        pool.shutdownNow();

        int expected = senders * perSender;
        waitUntil(() -> fake.binaries.size() == expected, 5000);
        assertEquals(0, fake.conflicts.get(), "同一 JDK WebSocket 不允许并发发送");
        assertEquals(expected, fake.binaries.size(), "并发入链不能丢帧");
        bridge.close();
    }

    @Test
    void functionCallRoundTripReturnsResponseWithBrowserResult() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 2000);
        attachUpstream(bridge, fake.proxy);

        handleUpstreamText(bridge, "{\"type\":\"FunctionCallRequest\",\"functions\":[{\"id\":\"f1\",\"name\":\"ui_click\","
                + "\"arguments\":\"{\\\"text\\\":\\\"立即预约\\\",\\\"nth\\\":2}\"}]}");
        assertEquals(1, listener.uiCommands.size());
        assertEquals("f1|ui_click|{\"text\":\"立即预约\",\"nth\":2}", listener.uiCommands.get(0));

        bridge.completeFunction("f1", "已点击第 2 个「立即预约」。");
        waitUntil(() -> !fake.texts.isEmpty(), 2000);
        String response = fake.texts.get(0);
        assertTrue(response.contains("\"type\":\"FunctionCallResponse\""));
        assertTrue(response.contains("\"id\":\"f1\""));
        assertTrue(response.contains("\"name\":\"ui_click\""));
        assertTrue(response.contains("已点击第 2 个「立即预约」。"));
        bridge.close();
    }

    @Test
    void unknownFunctionIsRejectedWithoutAskingBrowser() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 2000);
        attachUpstream(bridge, fake.proxy);

        handleUpstreamText(bridge, "{\"type\":\"FunctionCallRequest\",\"functions\":[{\"id\":\"f2\",\"name\":\"execute_task\",\"arguments\":\"{}\"}]}");
        assertEquals(0, listener.uiCommands.size(), "白名单外的函数不能下发浏览器");
        waitUntil(() -> !fake.texts.isEmpty(), 2000);
        assertTrue(fake.texts.get(0).contains("不支持的操作"));
        bridge.close();
    }

    @Test
    void cancelledRequestIgnoresDuplicateAndLateBrowserResponse() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 2000);
        attachUpstream(bridge, fake.proxy);
        String request = "{\"type\":\"FunctionCallRequest\",\"functions\":[{\"id\":\"f4\",\"name\":\"ui_click\"}]}";
        handleUpstreamText(bridge, request);
        handleUpstreamText(bridge, request);
        assertEquals(1, listener.uiCommands.size());
        handleUpstreamText(bridge, "{\"type\":\"FunctionCallCancelled\",\"id\":\"f4\"}");
        bridge.completeFunction("f4", "迟到的结果");
        assertTrue(fake.texts.isEmpty());
        bridge.close();
    }

    @Test
    void unansweredFunctionGetsTimeoutReplyOnlyOnce() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 120);
        attachUpstream(bridge, fake.proxy);

        handleUpstreamText(bridge, "{\"type\":\"FunctionCallRequest\",\"functions\":[{\"id\":\"f3\",\"name\":\"ui_snapshot\",\"arguments\":\"{}\"}]}");
        waitUntil(() -> fake.texts.stream().anyMatch(text -> text.contains("\"id\":\"f3\"")), 2000);
        String timeoutReply = fake.texts.stream().filter(text -> text.contains("\"id\":\"f3\"")).findFirst().orElseThrow();
        assertTrue(timeoutReply.contains("超时"));
        assertTrue(timeoutReply.contains("结果未知"));
        assertTrue(timeoutReply.contains("禁止重复提交"));

        int before = fake.texts.size();
        bridge.completeFunction("f3", "迟到的结果");
        Thread.sleep(120);
        assertEquals(before, fake.texts.size(), "超时后浏览器再回结果，不应重复应答");
        bridge.close();
    }

    @Test
    void objectArgumentsArePassedThroughAsJson() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 2000);
        attachUpstream(bridge, fake.proxy);

        handleUpstreamText(bridge, "{\"type\":\"FunctionCallRequest\",\"functions\":[{\"id\":\"f4\",\"name\":\"ui_click\","
                + "\"arguments\":{\"text\":\"查看详情\",\"nth\":1}}]}");
        assertEquals(1, listener.uiCommands.size());
        assertTrue(listener.uiCommands.get(0).contains("查看详情"));
        bridge.close();
    }

    @Test
    void injectedUserTextIsForwardedAsDeepgramInjectUserMessage() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 2000);
        attachUpstream(bridge, fake.proxy);

        bridge.injectUserMessage("  帮我点第二个立即预约  ");
        bridge.injectUserMessage("   "); // 空白不发送

        waitUntil(() -> fake.texts.size() == 1, 2000);
        String json = fake.texts.get(0);
        assertTrue(json.contains("\"type\":\"InjectUserMessage\""), "应转发为 Deepgram 的 InjectUserMessage：" + json);
        assertTrue(json.contains("\"content\":\"帮我点第二个立即预约\""), "文字应去掉首尾空白后作为 content：" + json);
        Thread.sleep(80);
        assertEquals(1, fake.texts.size(), "空白文字不应发给 Deepgram");
        bridge.close();
    }

    @Test
    void contextUpdateIsSentAsUpdateThinkWithPromptAndAllFunctions() throws Exception {
        FakeSocket fake = new FakeSocket();
        RecordingListener listener = new RecordingListener();
        DeepgramBridge bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 2000);
        attachUpstream(bridge, fake.proxy);
        handleUpstreamText(bridge, "{\"type\":\"SettingsApplied\"}"); // 上游就绪后才发 UpdateThink

        bridge.updateContext("当前页面：/membership「会员中心」\n弹窗：无");
        bridge.updateContext("   "); // 空白上下文不发送

        waitUntil(() -> fake.texts.size() == 1, 2000);
        String json = fake.texts.get(0);
        assertTrue(json.contains("\"type\":\"UpdateThink\""), "上下文要发 UpdateThink：" + json);
        assertTrue(json.contains("当前页面：/membership「会员中心」"), "上下文要进 prompt");
        assertTrue(json.contains("\"name\":\"ui_snapshot\"") && json.contains("\"name\":\"ui_find\"")
                && json.contains("\"name\":\"ui_click\""), "UpdateThink 替换 Think 配置时必须带上全部函数");
        assertTrue(json.contains("\"defer_until_eot\":false"), "只读观测函数不等 EOT");
        assertTrue(json.contains("\"defer_until_eot\":true"), "写操作函数仍要等用户说完再执行");
        Thread.sleep(80);
        assertEquals(1, fake.texts.size(), "空白上下文不发送");
        bridge.close();
    }
}
