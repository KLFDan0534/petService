package com.pet.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * AI 配置属性类，从 application.yml 的 ai.agent 前缀读取配置。
 * <p>
 * 智能客服、Agent、AI 报告共用这一套配置，所有值都以 yml 为准，修改后重启生效。
 */
@Configuration
@ConfigurationProperties(prefix = "ai.agent")
@Getter
@Setter
public class AiProperties {
    private String apiKey;
    private String model;
    private String endpoint;
    private int maxTokens;
    private double temperature;
    /** 是否请求模型返回思考过程(reasoning_content)。思考模式下多轮对话必须回传 reasoning_content，
     *  而 langchain4j 的 AiMessage 不保存该字段，会导致二次对话报 invalid_request_error。
     *  默认 false（关闭思考），走纯文本回复。 */
    private Boolean thinkingEnabled = false;
}
