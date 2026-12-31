package com.pet.membership.controller;

import lombok.RequiredArgsConstructor;
import com.pet.common.Result;
import com.pet.membership.dto.MembershipPurchaseRequestDTO;
import com.pet.membership.dto.UserMembershipDTO;
import com.pet.membership.service.MembershipService;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/membership")
@Tag(name = "【用户端】会员管理", description = "会员状态和有效期")
@RequiredArgsConstructor
public class MembershipController {
    private final MembershipService membershipService;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取我的会员状态", description = "获取当前用户会员状态、等级和到期时间")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<UserMembershipDTO> getMyMembership(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(membershipService.getCurrentMembership(token.getUserId()));
    }

    /**
     * 余额支付开通/续费会员
     *
     * <p>API: POST /api/membership/purchase</p>
     * <p>请求来源：前端会员中心-选择套餐后确认支付（会员订单已下线，不再先建订单再支付）</p>
     * <p>权限要求：已登录用户（@PreAuthorize("isAuthenticated()")）</p>
     * <p>输入参数：@body MembershipPurchaseRequestDTO - 套餐ID、支付密码、幂等请求ID</p>
     * <p>返回数据：UserMembershipDTO - 开通/续费后的会员状态（会员立即生效或顺延）</p>
     * <p>异常情况：400 - 套餐不可用、支付密码错误或余额不足；401 - 未登录；500 - 服务器内部错误</p>
     */
    @PostMapping("/purchase")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "余额支付开通/续费会员", description = "校验支付密码后扣余额并开通或续期会员，同时发放套餐赠券")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<UserMembershipDTO> purchase(@AuthenticationPrincipal JwtAuthenticationToken token,
                                              @Valid @RequestBody MembershipPurchaseRequestDTO request) {
        return Result.success(membershipService.purchase(token.getUserId(), request));
    }

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员获取用户会员状态", description = "管理员按状态查询用户会员记录")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<List<UserMembershipDTO>> listMembershipsForAdmin(@Parameter(description = "会员状态")
                                                                   @RequestParam(required = false) String status_wsh) {
        return Result.success(membershipService.listMembershipsForAdmin(status_wsh));
    }

    @PostMapping("/admin/users/expire")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "刷新过期会员", description = "管理员手动刷新已到期会员状态")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<Integer> expireMemberships() {
        return Result.success(membershipService.expireMemberships());
    }
}
