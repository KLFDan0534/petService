package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实连通性冒烟测试：用环境变量里的 Key 连 Deepgram，确认 Settings（含 6 个界面函数）被接受。
 * 不依赖 Spring / 数据库；没有 DEEPGRAM_API_KEY 时自动跳过。
 */
@EnabledIfEnvironmentVariable(named = "DEEPGRAM_API_KEY", matches = ".+")
class DeepgramBridgeTest {

    @Test
    void deepgramAcceptsVoiceSettings() throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        AtomicReference<String> error = new AtomicReference<>();
        DeepgramBridge.Listener listener = new DeepgramBridge.Listener() {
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
        };
        // 与线上一致：配置了 VOICE_PROXY_HOST/PORT 时走语音专用代理，否则直连
        String proxyHost = System.getenv("VOICE_PROXY_HOST");
        String proxyPort = System.getenv("VOICE_PROXY_PORT");
        DeepgramBridge bridge;
        if (proxyHost != null && !proxyHost.isBlank() && proxyPort != null && !proxyPort.isBlank()) {
            bridge = new DeepgramBridge(System.getenv("DEEPGRAM_API_KEY"),
                    "wss://agent.deepgram.com/v1/agent/converse", listener, proxyHost, Integer.parseInt(proxyPort));
        } else {
            bridge = new DeepgramBridge(System.getenv("DEEPGRAM_API_KEY"),
                    "wss://agent.deepgram.com/v1/agent/converse", listener);
        }
        try {
            bridge.connect();
            // Deepgram 的 WS 握手偶尔要十几秒（网络抖动），给足余量
            assertTrue(ready.await(45, TimeUnit.SECONDS), "45 秒内没有收到 Deepgram 的 SettingsApplied 或错误");
            assertTrue(error.get() == null, "Deepgram 连接失败：" + error.get());
        } finally {
            bridge.close();
        }
    }
}
