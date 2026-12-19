package com.pet.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.ai.entity.AiChatHistory;
import com.pet.ai.mapper.AiChatHistoryMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * AI 聊天记录持久化服务：表 {@code ai_chat_history_wsh} 的唯一读写入口。
 * <p>两类数据共用这张表、都从这里读写：</p>
 * <ul>
 *   <li>智能客服的历史会话：保存消息、会话列表、会话消息、清空会话；</li>
 *   <li>Agent 智能体的会话记忆：读取会话历史（转成 LangChain4j 的 ChatMessage）、保存消息、
 *       查会话归属、按会话清空。</li>
 * </ul>
 */
@Service
@Slf4j
public class AiChatHistoryService {

    private final AiChatHistoryMapper mapper;

    /**
     * 业务规则：依赖为 final 字段。
     * 注意事项：本类提供保存、会话列表、会话消息、清空会话等能力，会话 ID 由 newSessionId 生成。
     */
    public AiChatHistoryService(AiChatHistoryMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 保存一条聊天记录
     */
    public AiChatHistory save(Long userId, String sessionId, String role, String content, List<String> sources, Boolean needHuman) {
        AiChatHistory record = new AiChatHistory();
        record.setUser_id_wsh(userId);
        record.setSession_id_wsh(sessionId);
        record.setRole_wsh(role);
        record.setContent_wsh(content);
        record.setSources_wsh(sources != null && !sources.isEmpty() ? String.join(",", sources) : null);
        record.setNeed_human_wsh(needHuman);
        mapper.insert(record);
        return record;
    }

    /**
     * 保存一条聊天消息（简化版，无 sources/needHuman）
     */
    public AiChatHistory saveSimple(Long userId, String sessionId, String role, String content) {
        return save(userId, sessionId, role, content, null, null);
    }

    /**
     * 查询用户的会话列表（按最新消息时间倒序，每个 session 只取一条用于摘要）
     */
    public List<AiChatHistory> listSessions(Long userId) {
        LambdaQueryWrapper<AiChatHistory> wrapper = Wrappers.<AiChatHistory>lambdaQuery()
                .eq(AiChatHistory::getUser_id_wsh, userId)
                .orderByDesc(AiChatHistory::getCreated_at_wsh);
        return mapper.selectList(wrapper);
    }

    /**
     * 获取某个会话的所有消息（按时间正序，同一时刻按自增主键兜底）
     * <p>
     * 用户消息与助手回复在同一事务内连续插入，{@code created_at_wsh} 精度只到秒，
     * 只按时间排序时两者的先后顺序不确定（气泡会错位）。加自增主键做第二排序键后，
     * 「先插的在前」始终成立。
     */
    public List<AiChatHistory> getSessionMessages(Long userId, String sessionId) {
        LambdaQueryWrapper<AiChatHistory> wrapper = Wrappers.<AiChatHistory>lambdaQuery()
                .eq(AiChatHistory::getUser_id_wsh, userId)
                .eq(AiChatHistory::getSession_id_wsh, sessionId)
                .orderByAsc(AiChatHistory::getCreated_at_wsh)
                .orderByAsc(AiChatHistory::getId_wsh);
        return mapper.selectList(wrapper);
    }

    /**
     * 清空某个会话（逻辑删除）
     */
    public void clearSession(Long userId, String sessionId) {
        LambdaQueryWrapper<AiChatHistory> wrapper = Wrappers.<AiChatHistory>lambdaQuery()
                .eq(AiChatHistory::getUser_id_wsh, userId)
                .eq(AiChatHistory::getSession_id_wsh, sessionId);
        mapper.delete(wrapper);
    }

    /**
     * 生成一个新的会话 ID
     */
    public static String newSessionId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    // ────────────────────────────────────────────────────────────────────────
    // Agent 会话记忆用到的读写能力（原 AgentChatMemoryStore 的职责，已合并到此）
    // ────────────────────────────────────────────────────────────────────────

    /** 查询某个会话在数据库里的第一条记录（用于校验会话归属）；没有则返回 null。 */
    public AiChatHistory findFirstBySession(String sessionId) {
        return mapper.selectOne(Wrappers.<AiChatHistory>lambdaQuery()
                .eq(AiChatHistory::getSession_id_wsh, sessionId)
                .last("limit 1"));
    }

    /**
     * 读取某个会话的全部问答历史，转成 LangChain4j 的 ChatMessage 列表给 Agent 记忆使用。
     * 排序与 {@link #getSessionMessages} 一致：时间正序 + 自增主键兜底。
     */
    public List<ChatMessage> listChatMessages(String sessionId) {
        List<AiChatHistory> rows = mapper.selectList(Wrappers.<AiChatHistory>lambdaQuery()
                .eq(AiChatHistory::getSession_id_wsh, sessionId)
                .orderByAsc(AiChatHistory::getCreated_at_wsh)
                .orderByAsc(AiChatHistory::getId_wsh));
        List<ChatMessage> messages = new ArrayList<>();
        if (rows == null) {
            return messages;
        }
        for (AiChatHistory row : rows) {
            if ("assistant".equals(row.getRole_wsh())) {
                messages.add(AiMessage.from(row.getContent_wsh()));
            } else {
                messages.add(UserMessage.from(row.getContent_wsh()));
            }
        }
        return messages;
    }

    /**
     * 保存一条 LangChain4j 消息（Agent 记忆落库用）。
     * <p>
     * AiServices 会向 ChatMemory 写入多种消息：SystemMessage（系统提示词）、UserMessage、
     * AiMessage、ToolExecutionResultMessage（工具调用结果）。这里只持久化用户问题和模型回答，
     * 其余类型（系统提示词每次请求由 @SystemMessage 重新注入，工具结果是一次性中间数据）不入库，
     * 否则读取时会被 listChatMessages() 误当成 UserMessage，污染上下文。
     * 模型纯工具调用轮次可能返回 null 文本，也不落库。
     * </p>
     */
    public void saveChatMessage(Long userId, String sessionId, ChatMessage chatMessage) {
        String role;
        String content;
        if (chatMessage instanceof AiMessage aiMessage) {
            role = "assistant";
            content = aiMessage.text();
        } else if (chatMessage instanceof UserMessage userMessage) {
            role = "user";
            content = userMessage.singleText();
        } else if (chatMessage instanceof SystemMessage || chatMessage instanceof ToolExecutionResultMessage) {
            return;
        } else {
            log.warn("跳过不支持持久化的消息类型: {}", chatMessage.getClass().getSimpleName());
            return;
        }
        if (content == null || content.isBlank()) {
            return;
        }
        save(userId, sessionId, role, content, null, null);
    }
}
