package com.pet.ai.voice;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 注册语音操作助手的 WebSocket 端点。
 * <p>
 * 鉴权不在拦截器里做：握手时 {@link VoiceWebSocketHandler} 自己用 {@code ?token=} 调
 * {@code SseTokenService} 校验，所以这里放行所有来源（开发时前端经 Vite 代理，Origin 不可控）。
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class VoiceWebSocketConfig implements WebSocketConfigurer {

    private final VoiceWebSocketHandler voiceWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(voiceWebSocketHandler, "/api/voice/ws").setAllowedOrigins("*");
    }
}
