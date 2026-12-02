package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 内容审核记录响应，含举报、审核结论与审核人信息。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>审核状态合法值来自 ReviewStatus：pending/approved/rejected；approve/reject 无前置态判断且无 CAS，可对已审核记录反复改写并并发覆盖。
 */
@Data
public class ContentReviewDTO {
    /**
     * 用途：审核记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "审核记录ID")
    private Long id_wsh;
    /**
     * 用途：目标类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "目标类型")
    private String target_type_wsh;
    /**
     * 用途：目标ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "目标ID")
    private Long target_id_wsh;
    /**
     * 用途：举报人ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "举报人ID")
    private Long reporter_id_wsh;
    /**
     * 用途：举报原因。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "举报原因")
    private String reason_wsh;
    /**
     * 用途：ReviewStatus.PENDING/APPROVED/REJECTED。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "审核状态")
    private String status_wsh;
    /**
     * 用途：审核人ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "审核人ID")
    private Long reviewer_id_wsh;
    /**
     * 用途：审核备注。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "审核备注")
    private String review_remark_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}