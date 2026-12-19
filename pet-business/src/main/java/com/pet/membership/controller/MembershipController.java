package com.pet.membership.controller;

import com.pet.common.Result;
import com.pet.membership.dto.UserMembershipDTO;
import com.pet.membership.service.MembershipService;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/membership")
@Tag(name = "【用户端】会员管理", description = "会员状态和有效期")
public class MembershipController {
    private final MembershipService membershipService;

    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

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
