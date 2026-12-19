package com.pet.ai.agent;

import com.pet.ai.service.AiChatHistoryService;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.memory.ChatMemory;

import java.util.ArrayList;
import java.util.List;

/**
 * 单个会话的记忆对象：实现 LangChain4j 的 {@link ChatMemory} 接口，负责窗口裁剪。
 * <p>
 * 职责（大白话）：
 * 1. 记住「我是哪个用户、哪个会话、窗口多大」；
 * 2. 写入时只追加、存全部历史（不删旧数据）；
 * 3. 读取时只返回最近 maxMessages 条给模型（裁剪发生在读取时，数据库里存的是完整历史）。
 * <p>
 * 本类**不是 Spring 单例**：每个会话一个实例，由 {@link AgentServiceImpl} 创建，
 * 各会话各用各的，互不干扰。所有数据库操作都委托给 {@link AiChatHistoryService}。
 */
public class AgentChatMemory implements ChatMemory {

    private final AiChatHistoryService historyService;
    private final Long userId;
    private final String sessionId;
    private final int maxMessages;

    /**
     * 单次请求内的工作记忆。langchain4j 的工具调用循环会在一次 chat() 内多次
     * add + messages()：先 add 模型的 AiMessage（带工具调用请求），再 add 各工具的
     * ToolExecutionResultMessage，然后再次 messages() 取全部上下文发下一轮模型请求。
     * ChatMemory 的接口语义要求「add 进去的消息必须能在 messages() 里立刻看到」。
     * <p>
     * 旧实现 messages() 每次都从数据库重读，但这两类中间消息不落库（见 saveChatMessage），
     * 于是模型每轮都看不到工具执行结果，误以为工具没执行，反复调用同一工具，
     * 最终触发 exceeded 100 tool calling round trips。
     * 这里用一个内存列表保证单次请求内消息完整可见；数据库仍负责跨请求的干净问答历史。
     */
    private final List<ChatMessage> workingMessages;

    /**
     * 构造一个单会话记忆对象。
     * 由 {@link AgentServiceImpl} 调用，不对外直接暴露。
     */
    public AgentChatMemory(AiChatHistoryService historyService, Long userId, String sessionId, int maxMessages) {
        this.historyService = historyService;
        this.userId = userId;
        this.sessionId = sessionId;
        this.maxMessages = maxMessages;
        // 用数据库里的干净问答历史初始化工作记忆，跨请求上下文不丢
        this.workingMessages = new ArrayList<>(historyService.listChatMessages(sessionId));
    }

    @Override
    public Object id() {
        return sessionId;
    }

    /** 写入一条消息：先加入请求内工作记忆（保证工具循环可见），再按需持久化到数据库。 */
    @Override
    public void add(ChatMessage message) {
        workingMessages.add(message);
        historyService.saveChatMessage(userId, sessionId, message);
    }

    /** 读取历史消息：取工作记忆中最近 maxMessages 条给模型。 */
    @Override
    public List<ChatMessage> messages() {
        int from = Math.max(0, workingMessages.size() - maxMessages);
        return new ArrayList<>(workingMessages.subList(from, workingMessages.size()));
    }

    /** 清空当前会话的记忆。 */
    @Override
    public void clear() {
        historyService.clearSession(userId, sessionId);
    }
}
