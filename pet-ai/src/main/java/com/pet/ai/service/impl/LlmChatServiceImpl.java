package com.pet.ai.service.impl;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AI 对话服务实现：用配置类备好的阻塞模型 {@link ChatModel} 调一次，拿整段回复。
 * <p>
 * 模型构建统一在 {@link com.pet.ai.config.AiModelConfig} 里完成；本类只管把消息转成
 * LangChain4j 格式、调模型、取回复，任何异常吞掉返回 null，让调用方（AI 报告）走模板兜底。
 * </p>
 */
@Service
public class LlmChatServiceImpl {

    private static final Logger log = LoggerFactory.getLogger(LlmChatServiceImpl.class);

    private final ChatModel chatModel;

    public LlmChatServiceImpl(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    /**
     * AI单轮对话实现
     *
     * 业务作用：将systemPrompt和userMessage组装为两元素消息列表，委托给多轮对话方法chat(List)执行。
     * 业务规则：始终添加两条消息（system + user），不做空值过滤。
     * 异常情况：无直接异常，由底层chat(List)方法处理。
     * 注意事项：不校验systemPrompt和userMessage是否为null或空。
     */
    public String chat(String systemPrompt, String userMessage) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userMessage));
        return chat(messages);
    }

    /**
     * AI多轮对话实现
     *
     * 业务作用：将Map格式消息列表转换为langchain4j的ChatMessage列表，调用ChatModel获取AI回复。
     * 业务规则：消息转换不校验content是否为空。
     * 异常情况：any Exception被捕获（包括模型未配置时占位模型抛出的异常），记录error日志，返回null。不向上抛出异常。
     * 注意事项：所有异常统一吞掉返回 null，调用方（AI 报告）据此降级为模板内容。
     */
    public String chat(List<Map<String, String>> messageList) {
        //  转换成langchain4j的message,存入列表中
        try {
            List<ChatMessage> langchainMessages = new ArrayList<>();
            for (Map<String, String> msg : messageList) {
                String role = msg.get("role");
                String content = msg.get("content");
                if ("system".equals(role)) {
                    langchainMessages.add(new SystemMessage(content));
                } else if ("assistant".equals(role)) {
                    langchainMessages.add(new AiMessage(content));
                } else {
                    langchainMessages.add(new UserMessage(content));
                }
            }

            // 构建请求
            ChatRequest request = ChatRequest.builder()
                    .messages(langchainMessages)
                    .build();
            var response = chatModel.chat(request);
            String content = response.aiMessage().text();
            log.debug("LangChain4j的AI的回复接收 ({} chars)", content != null ? content.length() : 0);
            if (content == null || content.isBlank()) {
                // 思考型模型（如 glm-5.3-flash）若 reasoning 耗尽了 max_tokens，content 可能为空
                log.warn("AI 回复内容为空（可能思考过程过长被截断，可调大 max-tokens）");
                return null;
            }
            return content;
        } catch (Exception e) {
            log.error("未能调用ai: {}", e.getMessage());
            return null;
        }
    }
}
