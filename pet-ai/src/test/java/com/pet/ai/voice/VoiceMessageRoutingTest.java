package com.pet.ai.voice;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 浏览器文本消息路由测试（假上游 WebSocket，不连网）：
 * - 上游未就绪时收到的 context 先缓存，SettingsApplied 后立刻补发 UpdateThink；
 * - user_text → InjectUserMessage、ui_result → FunctionCallResponse；
 * - 连续 context 合并限频（只保留最新一条，延迟发送），超长上下文按码点截断；
 * - 非法 JSON / 未知类型不抛错、不误发。
 */
class VoiceMessageRoutingTest {

    @Test
    void voiceTraceOnlyLogsAllowedMetadataAndNeverForwardsIt() throws Exception {
        Fixture fixture = new Fixture();
        Logger logger = (Logger) LoggerFactory.getLogger(VoiceWebSocketHandler.class);
        ListAppender<ILoggingEvent> captured = new ListAppender<>();
        captured.start();
        logger.addAppender(captured);
        try {
            String payload = """
                    {"type":"voice_trace","event_wsh":"returned","tool_wsh":"ui_click",
                     "turn_wsh":2,"elapsed_ms_wsh":120,"count_wsh":1,"content":"13800000000"}
                    """;
            fixture.handler.handleTextMessage(fixture.session, new TextMessage(payload));
            fixture.handler.handleTextMessage(fixture.session, new TextMessage(payload.replace("returned", "13800000000")));
            fixture.handler.handleTextMessage(fixture.session, new TextMessage(payload.replace("ui_click", "13800000000")));
            assertEquals(1, captured.list.size());
            String line = captured.list.get(0).getFormattedMessage();
            assertTrue(line.contains("event=returned elapsed_ms=120 count=1"));
            assertFalse(line.contains("13800000000"));
            assertTrue(fixture.fake.texts.isEmpty());
        } finally {
            logger.detachAppender(captured);
            captured.stop();
            fixture.bridge.close();
        }
    }

    @Test
    void pendingContextBeforeReadyIsFlushedOnSettingsApplied() throws Exception {
        Fixture f = new Fixture();

        // 上游还没 SettingsApplied：context 先缓存，不立刻发
        f.handler.handleTextMessage(f.session, new TextMessage("{\"type\":\"context\",\"text\":\"当前页面：/coupons「优惠券」\\n弹窗：无\"}"));
        Thread.sleep(120);
        assertEquals(0, count(f.fake.texts, "UpdateThink"), "上游未就绪时不能发 UpdateThink");

        // SettingsApplied 到达：立刻补发缓存的上下文
        settingsApplied(f.bridge);
        waitUntil(() -> count(f.fake.texts, "UpdateThink") == 1, 2000);
        String update = f.fake.texts.stream().filter(t -> t.contains("UpdateThink")).findFirst().orElse("");
        assertTrue(update.contains("当前页面：/coupons「优惠券」"), "就绪后应补发缓存上下文：" + update);
        assertTrue(update.contains("\"name\":\"ui_click\""), "UpdateThink 必须带全部函数");
        f.bridge.close();
    }

    @Test
    void routesContextThenUserTextInOrderAndCoalescesRapidContextUpdates() throws Exception {
        Fixture f = new Fixture();
        settingsApplied(f.bridge);

        // 与前端一致：先推上下文，再发用户文字
        f.handler.handleTextMessage(f.session, new TextMessage("{\"type\":\"context\",\"text\":\"当前页面：/membership「会员中心」\\n弹窗：无\"}"));
        f.handler.handleTextMessage(f.session, new TextMessage("{\"type\":\"user_text\",\"text\":\"帮我点第二个立即预约\"}"));
        f.handler.handleTextMessage(f.session, new TextMessage("not-json-at-all"));
        f.handler.handleTextMessage(f.session, new TextMessage("{\"type\":\"unknown\",\"text\":\"忽略\"}"));
        f.handler.handleTextMessage(f.session, new TextMessage("{\"type\":\"ui_result\",\"id\":\"f1\",\"content\":\"已点击\"}"));

        waitUntil(() -> count(f.fake.texts, "UpdateThink") == 1 && count(f.fake.texts, "InjectUserMessage") == 1, 2000);
        int updateIndex = indexOf(f.fake.texts, "UpdateThink");
        int injectIndex = indexOf(f.fake.texts, "InjectUserMessage");
        assertTrue(updateIndex < injectIndex, "上下文 UpdateThink 必须先于用户文字 InjectUserMessage 到达上游（FIFO）");
        assertTrue(f.fake.texts.get(injectIndex).contains("帮我点第二个立即预约"), "user_text 应转发为 InjectUserMessage");

        // 连续快速推两条 context：300ms 内合并，只保留最新一条并延迟发送；超长内容按码点截断
        String longContext = "y".repeat(VoiceSettings.MAX_CONTEXT_CHARS + 300);
        f.handler.handleTextMessage(f.session, new TextMessage("{\"type\":\"context\",\"text\":\"当前页面：/services「预约服务」\"}"));
        f.handler.handleTextMessage(f.session, new TextMessage("{\"type\":\"context\",\"text\":\"" + longContext + "\"}"));
        waitUntil(() -> count(f.fake.texts, "UpdateThink") == 2, 2000);
        Thread.sleep(350);
        assertEquals(2, count(f.fake.texts, "UpdateThink"), "300ms 内的连续 context 应合并为一条");
        String second = f.fake.texts.stream().filter(t -> t.contains("UpdateThink")).skip(1).findFirst().orElse("");
        assertTrue(second.contains("y".repeat(VoiceSettings.MAX_CONTEXT_CHARS) + "…"), "超长上下文应截断到上限并加省略号");
        assertFalse(second.contains("y".repeat(VoiceSettings.MAX_CONTEXT_CHARS + 5)), "截断后不能包含超长原文");
        assertFalse(second.contains("预约服务"), "合并后只保留最新一条上下文");
        f.bridge.close();
    }

    /** 一套测试夹具：handler + 已挂好假上游的 bridge + 假会话。 */
    private static final class Fixture {
        final VoiceWebSocketHandler handler;
        final VoiceFunctionCallTest.FakeSocket fake = new VoiceFunctionCallTest.FakeSocket();
        final VoiceFunctionCallTest.RecordingListener listener = new VoiceFunctionCallTest.RecordingListener();
        final DeepgramBridge bridge;
        final WebSocketSession session = fakeSession("s1");

        Fixture() throws Exception {
            handler = new VoiceWebSocketHandler("test-key", "wss://invalid", 2, "", 0);
            bridge = new DeepgramBridge("test-key", "wss://invalid", listener, 2000);
            attachUpstream(bridge, fake.proxy);
            attachBridge(handler, "s1", bridge);
        }
    }

    private static void settingsApplied(DeepgramBridge bridge) throws Exception {
        Method method = DeepgramBridge.class.getDeclaredMethod("handleUpstreamText", String.class);
        method.setAccessible(true);
        method.invoke(bridge, "{\"type\":\"SettingsApplied\"}");
    }

    private static long count(List<String> texts, String needle) {
        return texts.stream().filter(t -> t.contains(needle)).count();
    }

    private static int indexOf(List<String> texts, String needle) {
        for (int i = 0; i < texts.size(); i++) {
            if (texts.get(i).contains(needle)) {
                return i;
            }
        }
        return -1;
    }

    private static void attachUpstream(DeepgramBridge bridge, Object socket) throws Exception {
        Field field = DeepgramBridge.class.getDeclaredField("upstream");
        field.setAccessible(true);
        field.set(bridge, socket);
    }

    @SuppressWarnings("unchecked")
    private static void attachBridge(VoiceWebSocketHandler handler, String sessionId, DeepgramBridge bridge) throws Exception {
        Field field = VoiceWebSocketHandler.class.getDeclaredField("bridges");
        field.setAccessible(true);
        ((Map<String, DeepgramBridge>) field.get(handler)).put(sessionId, bridge);
    }

    private static WebSocketSession fakeSession(String id) {
        return (WebSocketSession) Proxy.newProxyInstance(
                WebSocketSession.class.getClassLoader(), new Class<?>[]{WebSocketSession.class},
                (proxy, method, args) -> "getId".equals(method.getName()) ? id : null);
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
}
