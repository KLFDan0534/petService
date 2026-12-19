package com.pet.ai.agent;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

/**
 * LangChain4j 的声明式智能体接口。
 * <p>
 * 只写一个方法签名，不用写实现：AiServices 会在运行时生成代理，
 * 自动把 {@link AgentTools} 里带 @Tool 的方法注册成工具，并自动完成
 * 「模型返回工具调用 → 执行 Java 方法 → 把结果交回模型 → 直到模型给出最终回答」整个循环。
 * <p>
 * 流式模式下返回 {@link TokenStream}：调用方用 onPartialResponse 逐段接收正文增量，
 * onToolExecuted 感知工具调用，onCompleteResponse / onError 收尾。
 */
public interface AgentAssistant {

    /** 发送一条用户消息，返回流式回复；userId 通过 @MemoryId 传给工具，不暴露给模型。 */
    @SystemMessage(fromResource = "systemPrompt.txt")
    TokenStream chat(@MemoryId Long userId, @UserMessage String message);
}
