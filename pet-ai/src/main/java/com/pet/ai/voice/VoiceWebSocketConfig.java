package com.pet.ai.voice;

import com.pet.security.SseTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import java.util.Arrays;

/**
 * 注册语音操作助手的 WebSocket 端点。
 * <p>
 * 握手拦截器 {@link VoiceHandshakeInterceptor} 在升级前校验 {@code ?token=JWT}，
 * 校验失败直接 403、不建立 WebSocket 会话。
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class VoiceWebSocketConfig implements WebSocketConfigurer {

    private final VoiceWebSocketHandler voiceWebSocketHandler;
    private final SseTokenService sseTokenService;

    /** 允许的握手来源（逗号分隔），默认 * 只适合本地开发；上线应配置为站点域名。 */
    @Value("${ai.voice.allowed-origins:*}")
    private String allowedOrigins;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        String[] origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toArray(String[]::new);
        registry.addHandler(voiceWebSocketHandler, "/api/voice/ws")
                .addInterceptors(new VoiceHandshakeInterceptor(sseTokenService))
                .setAllowedOrigins(origins.length == 0 ? new String[]{"*"} : origins);
    }
}
