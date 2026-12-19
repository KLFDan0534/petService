package com.pet.ai.controller;

import com.pet.ai.agent.AgentBookingService;
import com.pet.ai.agent.AgentService;
import com.pet.ai.dto.AgentChatRequestDTO;
import com.pet.common.Result;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 智能体对话入口：模型自主决定调用哪些工具，以 SSE 流式返回最终回复与工具调用进度。
 */
@RestController
@RequestMapping("/api/agent")
@Tag(name = "【AI】智能体", description = "会调用平台工具的宠物服务助手")
public class AgentController {

    private final AgentService agentService;

    private final AgentBookingService bookings;

    public AgentController(AgentService agentService, AgentBookingService bookings) {
        this.bookings = bookings;
        this.agentService = agentService;
    }

    /**
     * 发送一条消息（SSE 流式）。首轮不传 session_id_wsh，服务端通过 meta 事件返回；续轮带上它延续上下文。
     * <p>事件：meta → tool* → delta* → booking? → done / error。</p>
     * <p>建流前失败（参数校验、未登录、模型未配置、会话无权限）仍返回普通 JSON 错误响应。</p>
     */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "智能体对话（流式）", description = "SSE 事件：meta 会话信息、tool 工具调用进度、delta 正文增量、booking 预约预览、done 完整回复、error 错误")
    public SseEmitter chat(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @Valid @RequestBody AgentChatRequestDTO request) {
        return agentService.chat(token.getUserId(), request);
    }

    @PostMapping("/booking/coupon")
    @PreAuthorize("isAuthenticated()")
    public Result<AgentBookingService.Preview> changeCoupon(@AuthenticationPrincipal JwtAuthenticationToken token,
            @Valid @RequestBody AgentBookingService.ChangeCoupon body) {
        return Result.success(bookings.changeCoupon(token.getUserId(), body));
    }

    @PostMapping("/booking/confirm")
    @PreAuthorize("isAuthenticated()")
    public Result<Long> confirm(@AuthenticationPrincipal JwtAuthenticationToken token,
            @Valid @RequestBody AgentBookingService.Confirm body) {
        return Result.success(bookings.confirm(token.getUserId(), body));
    }

    /** 清除某个会话的记忆。 */
    @DeleteMapping("/sessions/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "清除会话", description = "删除当前用户指定会话的上下文记忆")
    public Result<Void> clearSession(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @PathVariable String sessionId) {
        agentService.clearSession(token.getUserId(), sessionId);
        return Result.success();
    }
}
