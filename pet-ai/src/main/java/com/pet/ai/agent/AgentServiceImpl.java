package com.pet.ai.agent;

import com.pet.ai.dto.AgentChatRequestDTO;
import com.pet.ai.dto.AgentChatResponseDTO;
import com.pet.ai.entity.AiChatHistory;
import com.pet.ai.service.AiChatHistoryService;
import com.pet.common.BusinessException;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

/**
 * Agent 核心：用 LangChain4j 的 AiServices 自动装配智能体，以 SSE 流式返回。
 * <p>
 * 这里不再手写「模型 → 工具 → 观察 → 模型」循环，只做四件事：
 * 1. 管理会话记忆：生成会话 ID、校验会话归属、创建/清除单会话记忆对象（原 AgentMemory 的职责已合并到这里）；
 * 2. 用 AiServices 把流式模型、系统提示词、工具 Bean（@Tool 方法）和记忆组装成 {@link AgentAssistant} 代理；
 * 3. 调用 chat(userId, message) 拿到 TokenStream，把增量正文、工具调用进度、完成/错误转成 SSE 事件推给前端；
 * 4. 把模型异常包装成 error 事件。
 * <p>
 * 事件协议：
 * <ul>
 *   <li>{@code meta}  {"session_id_wsh":"..."} 首帧，下发会话 ID</li>
 *   <li>{@code tool}  {"name":"listMyPets"} 模型调用了一个工具（前端显示进度提示）</li>
 *   <li>{@code delta} {"text":"..."} 回答正文增量</li>
 *   <li>{@code booking} 服务端报价与一次性确认凭证，仅在成功完成最后一轮后可选发送一次</li>
 *   <li>{@code done}  {"reply_wsh":"...","session_id_wsh":"..."} 回答完成（完整正文）</li>
 *   <li>{@code error} {"code":502,"message":"..."} 出错，随后流关闭</li>
 * </ul>
 */
@Service
public class AgentServiceImpl implements AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentServiceImpl.class);

    private static final String EVENT_META = "meta";
    private static final String EVENT_TOOL = "tool";
    private static final String EVENT_DELTA = "delta";
    private static final String EVENT_DONE = "done";
    private static final String EVENT_ERROR = "error";

    /** 每个会话最多保留多少条消息给模型（窗口大小）。 */
    private static final int MAX_MESSAGES = 20;

    private final StreamingChatModel streamingChatModel;
    private final AiChatHistoryService historyService;
    private final AgentTools agentTools;
    private final AgentBookingService bookings;

    public AgentServiceImpl(StreamingChatModel streamingChatModel, AiChatHistoryService historyService, AgentTools agentTools,
                            AgentBookingService bookings) {
        this.streamingChatModel = streamingChatModel;
        this.historyService = historyService;
        this.agentTools = agentTools;
        this.bookings = bookings;
    }

    @Override
    public SseEmitter chat(Long userId, AgentChatRequestDTO request) {
        String message = request.getMessage_wsh().trim();
        if (message.matches("(?s).*(?<![0-9])[0-9]{6}(?![0-9]).*")) {
            throw new BusinessException(400, "请勿在聊天中发送六位密码或验证码");
        }
        String sessionId = request.getSession_id_wsh() == null || request.getSession_id_wsh().isBlank()
                ? AiChatHistoryService.newSessionId()
                : request.getSession_id_wsh().trim();

        // 建流前的准备同步执行：会话归属校验（403）失败时还没开始 SSE，
        // 仍由全局异常处理器返回普通 JSON 错误，前端按非 event-stream 响应解析 message。
        ChatMemory chatMemory = getOrCreateMemory(userId, sessionId);

        // AiServices 生成代理：自动把 @Tool 方法转成工具清单，并自动跑完工具调用循环
        var bookingTools = new AgentBookingTools(bookings);
        AgentAssistant assistant = AiServices.builder(AgentAssistant.class)
                .streamingChatModel(streamingChatModel)
                .chatMemory(chatMemory)
                .tools(agentTools, bookingTools)
                .build();

        SseEmitter emitter = new SseEmitter(0L);
        send(emitter, EVENT_META, Map.of("session_id_wsh", sessionId));

        TokenStream tokenStream = assistant.chat(userId, message);
        tokenStream
                .onPartialResponse(text -> send(emitter, EVENT_DELTA, Map.of("text", text)))
                .onToolExecuted(tool -> send(emitter, EVENT_TOOL, Map.of("name", tool.request().name())))
                .onCompleteResponse(response -> {
                    // onCompleteResponse 只在最终回答轮触发；工具调用轮的中间响应不会走到这里
                    String reply = response.aiMessage() == null ? null : response.aiMessage().text();
                    if (reply == null || reply.isBlank()) {
                        send(emitter, EVENT_ERROR, Map.of("code", 502, "message", "AI 未返回有效回复，请稍后重试"));
                    } else {
                        if (bookingTools.preview() != null) send(emitter, "booking", bookingTools.preview());
                        send(emitter, EVENT_DONE, new AgentChatResponseDTO(reply, sessionId));
                        log.info("Agent 会话 {} 完成一轮对话，用户 {}", sessionId, userId);
                    }
                    emitter.complete();
                })
                .onError(error -> {
                    log.error("Agent 调用失败: {}", error.getMessage(), error);
                    send(emitter, EVENT_ERROR, errorPayload(error));
                    emitter.complete();
                });

        try {
            // start() 触发模型请求；OpenAI 流式客户端回调在 HTTP 客户端线程上异步执行，不阻塞当前线程
            tokenStream.start();
        } catch (Exception e) {
            log.error("Agent 启动流式调用失败: {}", e.getMessage(), e);
            send(emitter, EVENT_ERROR, errorPayload(e));
            emitter.complete();
        }
        return emitter;
    }

    /** 发送一个 SSE 事件（对象由 Spring 序列化为 JSON）；客户端已断开时只记日志，不打断模型回调。 */
    private void send(SseEmitter emitter, String eventName, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload));
        } catch (IOException | IllegalStateException e) {
            log.warn("SSE 事件发送失败（客户端可能已断开）: event={}, reason={}", eventName, e.toString());
        }
    }

    /** 异常转 error 事件载荷：业务异常保留原 code/message，其它统一按 502 包装。 */
    private Map<String, Object> errorPayload(Throwable error) {
        Throwable cause = error;
        while ((cause.getMessage() == null || cause.getMessage().isBlank())
                && cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        if (cause instanceof BusinessException businessException) {
            return Map.of("code", businessException.getCode(), "message", businessException.getMessage());
        }
        String detail = cause.getMessage() == null || cause.getMessage().isBlank() ? "未知错误" : cause.getMessage();
        return Map.of("code", 502, "message", "AI 调用失败：" + detail);
    }

    @Override
    public void clearSession(Long userId, String sessionId) {
        AiChatHistory record = historyService.findFirstBySession(sessionId);
        if (record == null) {
            return;
        }
        if (!record.getUser_id_wsh().equals(userId)) {
            throw new BusinessException(403, "无权访问该会话");
        }
        historyService.clearSession(userId, sessionId);
    }

    // ────────────────────────────────────────────────────────────────────────
    // 会话记忆管理（原 AgentMemory 的职责，已合并到此）
    // ────────────────────────────────────────────────────────────────────────

    /**
     * 取（或创建）某个会话的记忆对象。
     * <p>先查该会话在数据库里的归属，确认是当前用户后，创建一个单会话记忆对象返回。
     * 会话不存在则放行（首条消息写入时会绑定当前用户）。</p>
     */
    private ChatMemory getOrCreateMemory(Long userId, String sessionId) {
        AiChatHistory record = historyService.findFirstBySession(sessionId);
        if (record != null && !record.getUser_id_wsh().equals(userId)) {
            throw new BusinessException(403, "无权访问该会话");
        }
        return new AgentChatMemory(historyService, userId, sessionId, MAX_MESSAGES);
    }
}
