package com.pet.order.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.service.MerchantService;
import com.pet.common.BusinessException;
import com.pet.common.PageResult;
import com.pet.common.Result;
import com.pet.order.dto.RefundDTO;
import com.pet.security.JwtAuthenticationToken;
import com.pet.order.service.RefundService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

import com.pet.order.dto.RefundCreateRequestDTO;
import com.pet.order.dto.RefundMerchantRejectRequestDTO;
import com.pet.order.dto.RefundRejectRequestDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@RestController
@RequestMapping("/api/refunds")
@Tag(name = "【用户端】退款管理", description = "订单退款管理（用户申请/商家上报理由/管理员审核）")
@Slf4j
@RequiredArgsConstructor
public class RefundController {

    private final RefundService refundService;
    private final MerchantService merchantService;

    /**
     * 获取当前用户的退款列表
     * @param token 当前用户认证信息
     * @return 退款列表
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取我的退款列表", description = "获取当前用户的退款列表")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<List<RefundDTO>> listMyRefunds(@AuthenticationPrincipal JwtAuthenticationToken token) {
        log.info("调用 listMyRefunds()");
        return Result.success(refundService.listByOwner(token.getUserId()).stream().map(refund -> {
            RefundDTO dto = refundService.toDTO(refund);
            // 商家申诉理由仅用于平台审核参考，不下发给申请用户
            dto.setMerchant_reason_wsh(null);
            return dto;
        }).collect(Collectors.toList()));
    }

    /**
     * 创建退款申请
     * @param token 当前用户认证信息
     * @param body 请求体，包含order_id_wsh/orderId和reason_wsh/reason
     * @return 创建的退款
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "创建退款", description = "创建退款申请")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<RefundDTO> create(@AuthenticationPrincipal JwtAuthenticationToken token,
                                @Valid @RequestBody RefundCreateRequestDTO body) {
        log.info("调用 create()");
        return Result.success(refundService.toDTO(refundService.createRefundByOrderId(token.getUserId(), body.getOrder_id_wsh(), body.getReason_wsh())));
    }

    /**
     * 获取当前商家的退款列表
     * <p>
     * 商家只能看到本店订单的退款申请，包含用户填写的退款原因、当前订单状态与退款状态，
     * 用于判断是否提交申诉理由。
     *
     * @param token 当前商家认证信息
     * @return 本店退款列表
     */
    @GetMapping("/merchant")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "获取当前商家的退款列表", description = "商家查看本店订单的退款申请与用户退款原因")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "404", description = "商家不存在"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<List<RefundDTO>> listMerchantRefunds(@AuthenticationPrincipal JwtAuthenticationToken token) {
        log.info("调用 listMerchantRefunds()");
        Merchant merchant = requireMerchant(token);
        return Result.success(refundService.listByMerchant(merchant.getId_wsh()).stream()
                .map(refundService::toDTO)
                .collect(Collectors.toList()));
    }

    /**
     * 商家提交申诉理由
     * <p>
     * 宠物已送达/服务中的退款由平台管理员审核；商家查看用户原因后可提交申诉理由，
     * 理由仅保存在退款单上供管理员查看，不直接改变退款状态。
     *
     * @param token 当前商家认证信息
     * @param id    退款ID
     * @param body  请求体，merchant_reason_wsh 必填
     * @return 无返回值
     */
    @PostMapping("/{id}/merchant-reject")
    @PreAuthorize("hasRole('MERCHANT')")
    @Operation(summary = "商家提交申诉理由", description = "商家针对本店订单的待审核退款提交申诉理由，供管理员审核查看")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "404", description = "退款申请或订单不存在"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<Void> merchantReject(@AuthenticationPrincipal JwtAuthenticationToken token,
                                       @Parameter(description = "退款ID") @PathVariable Long id,
                                       @Valid @RequestBody RefundMerchantRejectRequestDTO body) {
        log.info("调用 merchantReject(): refundId={}", id);
        Merchant merchant = requireMerchant(token);
        refundService.submitMerchantRejectReason(merchant.getId_wsh(), id, body.getMerchant_reason_wsh());
        return Result.success();
    }

    /** 当前登录用户对应的商家；无商家档案时返回 404。 */
    private Merchant requireMerchant(JwtAuthenticationToken token) {
        Merchant merchant = merchantService.findByUserId(token.getUserId());
        if (merchant == null) {
            throw new BusinessException(404, "商家不存在");
        }
        return merchant;
    }

    /**
     * 管理员获取所有退款列表
     * @return 退款列表
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "获取所有退款列表", description = "管理员获取所有退款列表")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<List<RefundDTO>> listAll() {
        return Result.success(refundService.listAll().stream().map(refundService::toDTO).collect(Collectors.toList()));
    }

    /**
     * 分页获取所有退款列表（管理后台）
     *
     * <p>API: GET /api/refunds/all/page</p>
     * <p>为什么新增：原 /all 全量返回，退款记录持续增长后会拖慢后台页面。</p>
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数（建议 20/50/100）
     * @return 分页退款列表
     */
    @GetMapping("/all/page")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "分页获取所有退款列表", description = "按创建时间倒序，size 上限 100")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<PageResult<RefundDTO>> pageAll(@RequestParam(defaultValue = "1") Integer page,
                                                 @RequestParam(defaultValue = "20") Integer size) {
        return Result.success(refundService.pageAll(page, size));
    }

    /**
     * 管理员审核通过退款并立即完成退款
     * @param id 退款ID
     * @return 无返回值
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "审核通过并立即退款", description = "管理员审核通过退款，同一事务内完成转账并把退款单置为 completed、订单置为 refunded")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<Void> approve(@Parameter(description = "退款ID") @PathVariable Long id) {
        refundService.approveRefund(id);
        return Result.success();
    }

    /**
     * 管理员完成退款（兼容历史 approved 记录）
     * @param id 退款ID
     * @return 无返回值
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "完成退款（兼容历史记录）", description = "管理员完成历史已通过的退款；新流程通过接口已直接完成退款")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<Void> complete(@Parameter(description = "退款ID") @PathVariable Long id) {
        refundService.completeRefund(id);
        return Result.success();
    }

    /**
     * 管理员驳回退款
     * @param id 退款ID
     * @param body 请求体，驳回原因必填，会随站内信发给用户
     * @return 无返回值
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "驳回退款", description = "管理员驳回退款，必须填写驳回原因")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<Void> reject(@Parameter(description = "退款ID") @PathVariable Long id,
                               @Valid @RequestBody RefundRejectRequestDTO body) {
        refundService.rejectRefund(id, body.getReject_reason_wsh());
        return Result.success();
    }

}
