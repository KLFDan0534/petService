package com.pet.customer.controller;

import com.pet.common.PageResult;
import com.pet.common.Result;
import com.pet.customer.dto.TicketDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.dto.TicketMessageDTO;
import com.pet.customer.service.TicketService;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "历史工单", description = "仅发起人和管理员可查阅历史工单及留言")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping("/me")
    @Operation(summary = "查看本人历史工单")
    public Result<List<TicketDTO>> listMyTickets(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(ticketService.listByUser(token.getUserId()));
    }

    @GetMapping
    @Operation(summary = "管理员分页查询历史工单")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<TicketDTO>> listAll(
            @AuthenticationPrincipal JwtAuthenticationToken token, TicketListRequestDTO pageParam) {
        return Result.success(new PageResult<>(ticketService.listPageForAdmin(
                pageParam, JwtAuthenticationToken.isAdmin(token))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查看历史工单详情")
    public Result<TicketDTO> getById(
            @AuthenticationPrincipal JwtAuthenticationToken token, @PathVariable Long id) {
        return Result.success(ticketService.getByIdForUser(id, token.getUserId(), JwtAuthenticationToken.isAdmin(token)));
    }

    @GetMapping("/{id}/messages")
    @Operation(summary = "查看历史工单留言")
    public Result<List<TicketMessageDTO>> listMessages(
            @AuthenticationPrincipal JwtAuthenticationToken token, @PathVariable Long id) {
        return Result.success(ticketService.listMessagesForUser(id, token.getUserId(), JwtAuthenticationToken.isAdmin(token)));
    }
}
