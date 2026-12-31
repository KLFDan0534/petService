package com.pet.customer.controller;

import lombok.RequiredArgsConstructor;
import com.pet.common.PageResult;
import com.pet.common.Result;
import com.pet.customer.dto.ComplaintCreateRequestDTO;
import com.pet.customer.dto.ComplaintDTO;
import com.pet.customer.dto.ComplaintEvidenceDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.dto.ComplaintMessageDTO;
import com.pet.customer.dto.ComplaintReviewRequestDTO;
import com.pet.customer.dto.ComplaintTargetsDTO;
import com.pet.customer.service.ComplaintService;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
@Tag(name = "【用户端】投诉管理", description = "投诉管理（用户投诉/管理员处理）")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取我的投诉列表")
    public Result<List<ComplaintDTO>> listMyComplaints(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(complaintService.listByOwner(token.getUserId()));
    }

    @GetMapping("/targets")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取本人订单及对应寄养员")
    public Result<ComplaintTargetsDTO> targets(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(complaintService.getTargets(token.getUserId()));
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员获取所有投诉列表")
    public Result<PageResult<ComplaintDTO>> listAll(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            TicketListRequestDTO pageParam) {
        // 角色标记一并下传，可见范围由服务层收敛
        return Result.success(new PageResult<>(complaintService.listPageForStaff(
                pageParam,
                JwtAuthenticationToken.isAdmin(token))));
    }

    @GetMapping("/{id}/evidence")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "获取投诉证据")
    public Result<ComplaintEvidenceDTO> evidence(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @PathVariable @Parameter(description = "投诉ID") Long id) {
        return Result.success(complaintService.getEvidenceForStaff(
                id,
                JwtAuthenticationToken.isAdmin(token)));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "创建平台投诉", description = "本人订单、服务或该单寄养员、文字与照片证据必填")
    public Result<ComplaintDTO> create(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @Valid @RequestBody ComplaintCreateRequestDTO request) {
        return Result.success(complaintService.create(request, token.getUserId()));
    }

    @GetMapping("/{id}/messages")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "本人或管理员查看历史投诉留言")
    public Result<List<ComplaintMessageDTO>> listMessages(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @PathVariable @Parameter(description = "投诉ID") Long id) {
        return Result.success(complaintService.listMessages(
                id, token.getUserId(), JwtAuthenticationToken.isAdmin(token)));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "受理投诉", description = "受理投诉进入处理中状态(pending -> processing)")
    public Result<ComplaintDTO> accept(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @PathVariable @Parameter(description = "投诉ID") Long id) {
        return Result.success(complaintService.accept(
                id,
                JwtAuthenticationToken.isAdmin(token)));
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "处理投诉")
    public Result<ComplaintDTO> resolve(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @PathVariable @Parameter(description = "投诉ID") Long id,
            @Valid @RequestBody ComplaintReviewRequestDTO request) {
        return Result.success(complaintService.processForStaff(
                id,
                request.getResult_wsh(),
                "resolved",
                JwtAuthenticationToken.isAdmin(token)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "驳回投诉")
    public Result<ComplaintDTO> reject(
            @AuthenticationPrincipal JwtAuthenticationToken token,
            @PathVariable @Parameter(description = "投诉ID") Long id,
            @Valid @RequestBody ComplaintReviewRequestDTO request) {
        return Result.success(complaintService.processForStaff(
                id,
                request.getResult_wsh(),
                "rejected",
                JwtAuthenticationToken.isAdmin(token)));
    }
}
