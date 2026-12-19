package com.pet.ai.agent;

import com.pet.ai.dto.AgentChatRequestDTO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 智能体服务：通过 LangChain4j 的 AiServices 自动完成「模型决策 → 调用工具 → 再问模型」循环。
 */
public interface AgentService {

    /**
     * 处理用户的一条消息，以 SSE 流式返回（text/event-stream）。
     * <p>session_id_wsh 为空表示新会话，服务端生成并通过 meta 事件返回；带旧 session_id_wsh 则沿用上下文。</p>
     * <p>事件：meta（sessionId）→ tool（工具调用进度）→ delta（正文增量）→ done（完整回复）/ error（错误）。</p>
     */
    SseEmitter chat(Long userId, AgentChatRequestDTO request);

    /** 清除某个会话的记忆（只能清自己的会话）。 */
    void clearSession(Long userId, String sessionId);
}
