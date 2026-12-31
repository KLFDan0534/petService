package com.pet.ai.voice;

import com.pet.common.BusinessException;
import com.pet.security.SseTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 握手拦截器：有效 token 放行并写入 userId；无效/缺失 token 在升级前就 403。 */
class VoiceHandshakeInterceptorTest {

    private static ServerHttpRequest request(String uri) {
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getURI()).thenReturn(URI.create(uri));
        return request;
    }

    @Test
    void validTokenPassesAndStoresUserId() {
        SseTokenService tokens = mock(SseTokenService.class);
        when(tokens.requireUserId("good-token")).thenReturn(7L);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        Map<String, Object> attributes = new HashMap<>();

        boolean allowed = new VoiceHandshakeInterceptor(tokens)
                .beforeHandshake(request("ws://localhost:8080/api/voice/ws?token=good-token"), response, null, attributes);

        assertTrue(allowed);
        assertEquals(7L, attributes.get(VoiceHandshakeInterceptor.ATTR_USER_ID));
    }

    @Test
    void missingTokenIsRejectedWith403() {
        SseTokenService tokens = mock(SseTokenService.class);
        when(tokens.requireUserId(null)).thenThrow(new BusinessException(401, "登录状态已失效，请重新登录"));
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        Map<String, Object> attributes = new HashMap<>();

        boolean allowed = new VoiceHandshakeInterceptor(tokens)
                .beforeHandshake(request("ws://localhost:8080/api/voice/ws"), response, null, attributes);

        assertFalse(allowed);
        assertTrue(attributes.isEmpty());
        verify(response).setStatusCode(HttpStatus.FORBIDDEN);
    }

    @Test
    void percentEncodedTokenIsDecodedExactlyOnce() {
        SseTokenService tokens = mock(SseTokenService.class);
        when(tokens.requireUserId("a+b")).thenReturn(3L);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        Map<String, Object> attributes = new HashMap<>();

        boolean allowed = new VoiceHandshakeInterceptor(tokens)
                .beforeHandshake(request("ws://localhost:8080/api/voice/ws?token=a%2Bb&x=1"), response, null, attributes);

        assertTrue(allowed);
        assertEquals(3L, attributes.get(VoiceHandshakeInterceptor.ATTR_USER_ID));
    }
}
