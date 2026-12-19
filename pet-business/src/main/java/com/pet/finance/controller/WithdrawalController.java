package com.pet.finance.controller;

import com.pet.common.Result;
import com.pet.finance.dto.WithdrawalApplyRequestDTO;
import com.pet.finance.dto.WithdrawalDTO;
import com.pet.finance.service.WithdrawalService;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/withdrawals")
@Tag(name = "【用户端】提现管理", description = "站内演示提现与个人记录")
public class WithdrawalController {

    private final WithdrawalService withdrawalService;

    public WithdrawalController(WithdrawalService withdrawalService) {
        this.withdrawalService = withdrawalService;
    }

    @GetMapping("/me")
    @Operation(summary = "获取我的提现记录", description = "获取当前用户的提现申请记录")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("isAuthenticated()")
    public Result<List<WithdrawalDTO>> listMyWithdrawals(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(withdrawalService.listByUser(token.getUserId())
                .stream()
                .map(withdrawalService::toDTO)
                .toList());
    }

    @PostMapping
    @Operation(summary = "申请提现", description = "演示提现：立即扣减余额并记流水，不向银行打款")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("isAuthenticated()")
    public Result<WithdrawalDTO> apply(@AuthenticationPrincipal JwtAuthenticationToken token,
                                       @RequestBody WithdrawalApplyRequestDTO body) {
        return Result.success(withdrawalService.toDTO(withdrawalService.apply(
                token.getUserId(),
                body.getAmount_wsh())));
    }
}
