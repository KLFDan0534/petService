package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 投诉详情响应，状态由服务端审核流维护。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>status_wsh 合法值来自 ComplaintServiceImpl 私有常量：pending/processing/resolved/rejected。
 */
@Data
public class ComplaintDTO {
    /**
     * 用途：投诉ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉ID")
    private Long id_wsh;
    /**
     * 用途：关联订单ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;
    /**
     * 用途：所属商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：投诉人ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉人ID")
    private Long owner_id_wsh;
    /**
     * 用途：投诉目标ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉目标ID")
    private Long target_id_wsh;
    /**
     * 用途：投诉目标类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉目标类型")
    private String target_type_wsh;
    /**
     * 用途：投诉人姓名。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉人姓名")
    private String owner_name_wsh;
    /**
     * 用途：投诉标题。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉标题")
    private String title_wsh;
    /**
     * 用途：投诉内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉内容")
    private String content_wsh;
    /**
     * 用途：图片列表。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "图片列表")
    private String images_wsh;
    /**
     * 用途：pending/processing/resolved/rejected。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "投诉状态")
    private String status_wsh;
    /**
     * 用途：处理结果。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "处理结果")
    private String result_wsh;
    /**
     * 用途：证据摘要。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "证据摘要")
    private ComplaintEvidenceSummaryDTO evidence_summary_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：status 服务端固定 pending）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：status 服务端固定 pending）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
