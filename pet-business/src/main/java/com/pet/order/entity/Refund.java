package com.pet.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 退款记录实体，映射 refund_wsh 表，记录订单退款申请、审核与打款进度。
 * <p>
 * 退款状态由 RefundStatus 常量 + Service 前置态判断与 CAS 推进；审核通过会同步订单状态，
 * 驳回则回退订单状态。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 */
@Getter
@Setter
@TableName("refund_wsh")
@Schema(description = "退款实体")
public class Refund {
    /**
     * 主键：退款记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 订单ID：退款关联的订单。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从订单上下文写入，客户端不可指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 订单号：退款记录冗余的业务单号，便于对账查询。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值）；由服务端从订单写入，客户端不可传入；
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "order_no_wsh")
    @Schema(description = "订单号")
    private String order_no_wsh;

    /**
     * 退款金额：本笔退款实际金额。
     * 约束：HARD（DB decimal(10,2) NOT NULL，无默认值）；由服务端按可退金额计算写入，
     * 客户端不可指定；NULL 触发 1048/1364。
     */
    @TableField(value = "amount_wsh")
    @Schema(description = "金额")
    private BigDecimal amount_wsh;

    /**
     * 退款原因：用户申请退款时填写的说明。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "reason_wsh")
    @Schema(description = "原因")
    private String reason_wsh;

    /** 驳回原因：由管理端在驳回时填写，随站内信一并告知用户 */
    @TableField(value = "reject_reason_wsh")
    @Schema(description = "驳回原因")
    private String reject_reason_wsh;

    /**
     * 商家申诉理由：由商家后台在退款待审核期间提交，供平台管理员审核时查看。
     * 约束：FREE（DB varchar(500) 可空，无 CHECK）；仅商家本人针对本店订单的待审核退款可写入，
     * 不改变退款状态，最终是否退款仍由管理员审核决定。
     */
    @TableField(value = "merchant_reason_wsh")
    @Schema(description = "商家申诉理由")
    private String merchant_reason_wsh;

    /**
     * 退款状态：退款单的生命周期状态。
     * 约束：LOGICAL（DB varchar(20) DEFAULT 'pending'，无 CHECK；Service 前置态判断 + CAS）。
     * 合法值：pending（申请中）/ approved（事务内过渡态，兼容历史数据）/ rejected（驳回）/ completed（完成）
     * （来源：RefundStatus）；pending 可审核通过并立即转 completed，或转 rejected。
     * 非法值处理：审核接口 CAS 失败抛 400；数据库可存任意字符串，直连改库写非法值会导致退款单
     * 在待审列表中漏查、流程卡死；客户端不可直接指定。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 退款前订单状态：审核驳回时用于把订单恢复到退款前的状态。
     * 约束：SOFT（DB varchar(30) 可空、无 CHECK）；由服务端在发起退款时快照写入，
     * 客户端不可指定；未在白名单内时回退 paid（来源：RefundServiceImpl.resolveStatusBeforeRefund）。
     */
    @TableField(value = "order_status_before_refund_wsh")
    @Schema(description = "退款前订单状态")
    private String order_status_before_refund_wsh;

    /**
     * 逻辑删除标志：0-未删除 1-已删除。
     * 约束：AUTO（@TableLogic + 全局 logic-delete-field 配置，DB tinyint DEFAULT 0）；
     * 删除时由 MyBatis-Plus 自动置 1，业务层不应手工写，@JsonIgnore 不对外输出。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间：退款记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：退款记录最后更新的服务端时间（如审核状态变更）。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
