package com.pet.ai.voice;

import com.pet.security.SseTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 语音 WebSocket 握手拦截器：在升级为 WebSocket 之前用 {@code ?token=JWT} 校验身份。
 * <p>
 * 为什么放在握手前而不是 {@code afterConnectionEstablished}：
 * 无效/过期 token 直接在 HTTP 握手阶段收到 403，不会走完 101 升级再断开；
 * 也不让未鉴权的连接进入 Spring 的 WebSocket 会话管理。校验通过后把 userId 放进会话属性，
 * {@link VoiceWebSocketHandler} 直接取用，不再自己解析 token。
 */
@RequiredArgsConstructor
public class VoiceHandshakeInterceptor implements HandshakeInterceptor {

    /** 会话属性名：通过校验的用户 id。 */
    static final String ATTR_USER_ID = "voiceUserId";

    private final SseTokenService sseTokenService;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        try {
            Long userId = sseTokenService.requireUserId(tokenOf(request.getURI()));
            attributes.put(ATTR_USER_ID, userId);
            return true;
        } catch (Exception e) {
            response.setStatusCode(HttpStatus.FORBIDDEN);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 无需处理
    }

    /** 从原始 query 串取 token 并解码一次（JWT 本身由 base64url 字符组成，解码后原样返回）。 */
    static String tokenOf(URI uri) {
        if (uri == null) {
            return null;
        }
        String query = uri.getRawQuery();
        if (query == null) {
            return null;
        }
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && "token".equals(pair.substring(0, eq))) {
                return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
