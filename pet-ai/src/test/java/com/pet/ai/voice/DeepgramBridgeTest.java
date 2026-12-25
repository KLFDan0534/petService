package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实连通性冒烟测试（没有 DEEPGRAM_API_KEY 时自动跳过）：
 * 1) Settings（含 8 个界面函数 + keyterms）被接受；
 * 2) UpdateThink 动态上下文生效：推送“当前页面：/membership「会员中心」”后，助手能据此回答当前页面。
 * 配置了 VOICE_PROXY_HOST/VOICE_PROXY_PORT 时走语音专用代理（与线上一致）。
 */
@EnabledIfEnvironmentVariable(named = "DEEPGRAM_API_KEY", matches = ".+")
class DeepgramBridgeTest {

    private static final String ENDPOINT = "wss://agent.deepgram.com/v1/agent/converse";

    private static DeepgramBridge buildBridge(DeepgramBridge.Listener listener) {
        String proxyHost = System.getenv("VOICE_PROXY_HOST");
        String proxyPort = System.getenv("VOICE_PROXY_PORT");
        if (proxyHost != null && !proxyHost.isBlank() && proxyPort != null && !proxyPort.isBlank()) {
            return new DeepgramBridge(System.getenv("DEEPGRAM_API_KEY"), ENDPOINT, listener, proxyHost, Integer.parseInt(proxyPort));
        }
        return new DeepgramBridge(System.getenv("DEEPGRAM_API_KEY"), ENDPOINT, listener);
    }

    @Test
    void deepgramAcceptsVoiceSettings() throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        AtomicReference<String> error = new AtomicReference<>();
        DeepgramBridge bridge = buildBridge(new DeepgramBridge.Listener() {
            @Override
            public void onReady() {
                ready.countDown();
            }

            @Override
            public void onEvent(String type, JsonNode message) {
                // 不做断言
            }

            @Override
            public void onUiCommand(String id, String name, String arguments) {
                // 冒烟测试不涉及语音指令
            }

            @Override
            public void onAudio(byte[] pcm) {
                // 不做断言
            }

            @Override
            public void onError(String message) {
                error.set(message);
                ready.countDown();
            }

            @Override
            public void onClosed() {
                // 不做断言
            }
        });
        try {
            bridge.connect();
            // Deepgram 的 WS 握手偶尔要十几秒（网络抖动），给足余量
            assertTrue(ready.await(45, TimeUnit.SECONDS), "45 秒内没有收到 Deepgram 的 SettingsApplied 或错误");
            assertTrue(error.get() == null, "Deepgram 连接失败：" + error.get());
        } finally {
            bridge.close();
        }
    }

    @Test
    void agentAnswersFromUpdatedPageContext() throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        CountDownLatch thinkUpdated = new CountDownLatch(1);
        AtomicReference<String> error = new AtomicReference<>();
        List<String> assistantTexts = new CopyOnWriteArrayList<>();
        DeepgramBridge bridge = buildBridge(new DeepgramBridge.Listener() {
            @Override
            public void onReady() {
                ready.countDown();
            }

            @Override
            public void onEvent(String type, JsonNode message) {
                if ("ThinkUpdated".equals(type)) {
                    thinkUpdated.countDown();
                }
                if ("ConversationText".equals(type) && "assistant".equals(message.path("role").asText())) {
                    assistantTexts.add(message.path("content").asText(""));
                }
            }

            @Override
            public void onUiCommand(String id, String name, String arguments) {
                // 不做断言
            }

            @Override
            public void onAudio(byte[] pcm) {
                // 不做断言
            }

            @Override
            public void onError(String message) {
                error.set(message);
                ready.countDown();
            }

            @Override
            public void onClosed() {
                // 不做断言
            }
        });
        try {
            bridge.connect();
            assertTrue(ready.await(45, TimeUnit.SECONDS), "45 秒内没有收到 SettingsApplied 或错误");
            assertTrue(error.get() == null, "Deepgram 连接失败：" + error.get());

            // 动态上下文：整段替换 Think 配置，把当前页面告诉模型；等 Deepgram 确认 ThinkUpdated 后再提问
            bridge.updateContext("当前页面：/membership「会员中心」\n弹窗：无");
            assertTrue(thinkUpdated.await(10, TimeUnit.SECONDS), "10 秒内没有收到 Deepgram 的 ThinkUpdated 确认");
            bridge.injectUserMessage("现在是什么页面？");

            long deadline = System.currentTimeMillis() + 20_000;
            while (System.currentTimeMillis() < deadline) {
                if (assistantTexts.stream().anyMatch(text -> text.contains("会员"))) {
                    break;
                }
                Thread.sleep(100);
            }
            boolean answered = assistantTexts.stream().anyMatch(text -> text.contains("会员"));
            assertTrue(answered, "助手应回答出上下文里的页面（会员中心），实际回复：" + assistantTexts);
            assertTrue(error.get() == null, "过程中出现错误：" + error.get());
        } finally {
            bridge.close();
        }
    }
}
