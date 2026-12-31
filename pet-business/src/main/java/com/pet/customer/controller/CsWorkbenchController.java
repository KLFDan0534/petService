package com.pet.customer.controller;

import com.pet.common.Result;
import com.pet.customer.dto.CsConversationDTO;
import com.pet.customer.dto.CsMerchantDTO;
import com.pet.customer.service.CsWorkbenchService;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cs-workbench")
@Tag(name = "【客服端】客服会话", description = "本人会话和获聘门店")
@PreAuthorize("hasAnyRole('ADMIN','CUSTOMER_SERVICE')")
public class CsWorkbenchController {

    private final CsWorkbenchService csWorkbenchService;

    public CsWorkbenchController(CsWorkbenchService csWorkbenchService) {
        this.csWorkbenchService = csWorkbenchService;
    }

    @GetMapping("/merchants")
    @Operation(summary = "我服务的商家列表")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问")
    })
    public Result<List<CsMerchantDTO>> merchants(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(csWorkbenchService.merchants(token.getUserId()));
    }

    @GetMapping("/conversations")
    @Operation(summary = "客服会话列表", description = "管理员或客服本人参与的会话，个人聊天请使用 /api/chat/conversations")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问")
    })
    public Result<List<CsConversationDTO>> conversations(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(csWorkbenchService.conversations(token.getUserId(), hasRole(token, "ADMIN")));
    }

    private boolean hasRole(JwtAuthenticationToken token, String role) {
        String authority = "ROLE_" + role;
        return token != null
                && token.getAuthorities().stream().anyMatch(a -> authority.equals(a.getAuthority()));
    }
}
