package com.pet.ai.config;

import com.pet.common.BusinessException;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * AI 模型装配：启动时按 ai.agent 配置把模型建好，业务层直接注入使用，不在业务类里构建模型。
 * <ul>
 *   <li>流式模型：给 Agent 智能体用（逐 token 回调，配合 SSE 推送给前端）</li>
 *   <li>阻塞模型：给 AI 报告生成用（一次调用拿整段回复，失败时调用方走模板兜底）</li>
 * </ul>
 * 未配置 API Key 时不阻断启动：返回一个“调用即报错”的占位模型，等真正用到时再提示去配置 key。
 */
@Configuration
public class AiModelConfig {

    private static final Logger log = LoggerFactory.getLogger(AiModelConfig.class);

    private static final String NO_KEY_MESSAGE = "AI 模型未配置，请在 application.yml 的 ai.agent 下配置 api-key";

    /** Agent 用的流式模型 Bean。 */
    @Bean
    public StreamingChatModel agentStreamingChatModel(AiProperties aiProperties) {
        logLoadedConfig(aiProperties);
        if (isBlankKey(aiProperties)) {
            return new StreamingChatModel() {
                @Override
                public void doChat(ChatRequest request, StreamingChatResponseHandler handler) {
                    throw new BusinessException(400, NO_KEY_MESSAGE);
                }
            };
        }
        // 思考模式开关：该平台默认走 thinking 模式，返回的 assistant 消息带 reasoning_content，
        // 而多轮对话要求原样回传 reasoning_content，langchain4j 的 AiMessage 不保存该字段，
        // 会导致第二轮报 invalid_request_error。默认关闭思考（thinking.type=disabled），
        // 让模型只返回纯 content，避免该问题。需要思考能力时把 thinking-enabled 设为 true。
        String thinkingType = Boolean.TRUE.equals(aiProperties.getThinkingEnabled()) ? "enabled" : "disabled";
        Map<String, Object> customParams = Map.of("thinking", Map.of("type", thinkingType));
        return OpenAiStreamingChatModel.builder()
                .baseUrl(endpoint(aiProperties))
                .apiKey(aiProperties.getApiKey())
                .modelName(aiProperties.getModel())
                .maxTokens(aiProperties.getMaxTokens())
                .temperature(aiProperties.getTemperature())
                .customParameters(customParams)
                .build();
    }

    /** AI 报告用的阻塞模型 Bean（保持原 LlmChatServiceImpl 的参数：不带 thinking 开关）。 */
    @Bean
    public ChatModel reportChatModel(AiProperties aiProperties) {
        if (isBlankKey(aiProperties)) {
            return new ChatModel() {
                @Override
                public ChatResponse doChat(ChatRequest request) {
                    throw new BusinessException(400, NO_KEY_MESSAGE);
                }
            };
        }
        return OpenAiChatModel.builder()
                .baseUrl(endpoint(aiProperties))
                .apiKey(aiProperties.getApiKey())
                .modelName(aiProperties.getModel())
                .maxTokens(aiProperties.getMaxTokens())
                .temperature(aiProperties.getTemperature())
                .build();
    }

    private boolean isBlankKey(AiProperties aiProperties) {
        return aiProperties.getApiKey() == null || aiProperties.getApiKey().isBlank();
    }

    private String endpoint(AiProperties aiProperties) {
        return aiProperties.getEndpoint().replaceAll("/+$", "");
    }

    /** 诊断日志：打印后端实际加载到的 AI 配置（key 脱敏），用于排查端点是否生效。 */
    private void logLoadedConfig(AiProperties aiProperties) {
        String apiKey = aiProperties.getApiKey();
        log.info("[AI诊断] 实际加载 endpoint={}, model={}, apiKey尾4位={}",
                aiProperties.getEndpoint(), aiProperties.getModel(),
                apiKey == null || apiKey.length() < 4 ? "(空)" : apiKey.substring(apiKey.length() - 4));
    }
}
