package com.pet.ai.voice;

import java.util.HashMap;
import java.util.Map;

/**
 * 每个用户同时在线的语音会话数限制。
 * <p>
 * 所有浏览器语音会话共用后端这一把 Deepgram Key：一个登录用户开几十个标签页脚本循环建连，
 * 就能把全站共享的 Deepgram 并发/额度打满。这里按 userId 计数，超过上限的新连接在升级后立刻被拒。
 * 语音会话数量极少（个位数），直接用 synchronized + HashMap，简单且不会算错。
 */
final class VoiceSessionLimiter {

    private final int maxPerUser;
    private final Map<Long, Integer> active = new HashMap<>();

    VoiceSessionLimiter(int maxPerUser) {
        this.maxPerUser = maxPerUser;
    }

    /** 尝试占用一个名额；超过上限返回 false。 */
    synchronized boolean tryAcquire(Long userId) {
        int next = active.getOrDefault(userId, 0) + 1;
        if (next > maxPerUser) {
            return false;
        }
        active.put(userId, next);
        return true;
    }

    /** 释放一个名额（连接关闭时调用，必须与成功的 tryAcquire 一一对应）。 */
    synchronized void release(Long userId) {
        int next = active.getOrDefault(userId, 0) - 1;
        if (next <= 0) {
            active.remove(userId);
        } else {
            active.put(userId, next);
        }
    }
}
