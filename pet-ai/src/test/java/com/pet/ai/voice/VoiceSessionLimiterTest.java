package com.pet.ai.voice;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 每用户并发会话名额：超限拒绝、不同用户互不影响、释放后可再次占用。 */
class VoiceSessionLimiterTest {

    @Test
    void limitsPerUserAndReleasesSlots() {
        VoiceSessionLimiter limiter = new VoiceSessionLimiter(2);

        assertTrue(limiter.tryAcquire(1L));
        assertTrue(limiter.tryAcquire(1L));
        assertFalse(limiter.tryAcquire(1L), "同一用户第 3 个会话应被拒绝");
        assertTrue(limiter.tryAcquire(2L), "其他用户不受影响");

        limiter.release(1L);
        assertTrue(limiter.tryAcquire(1L), "释放一个名额后应能再占");

        // 多余的 release 不能把计数减成负数
        limiter.release(1L);
        limiter.release(1L);
        limiter.release(1L);
        limiter.release(1L);
        assertTrue(limiter.tryAcquire(1L));
        assertTrue(limiter.tryAcquire(1L));
        assertFalse(limiter.tryAcquire(1L));
    }
}
