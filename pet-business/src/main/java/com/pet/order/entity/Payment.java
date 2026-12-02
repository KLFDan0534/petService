package com.pet.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 支付记录实体，映射 payment_wsh 表，记录订单预付及晚接补费等支付流水。
 * <p>
 * 一次订单可对应多条支付记录：purpose 为 order 的原预付，以及 purpose 为 night_overtime 的晚接补费；
 * 支付状态流转由支付服务内部固定值写入，客户端不能直接改状态。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * pay_no_wsh 上有唯一约束；支付状态无常量类，仅Service 硬编码字面量（来源：04-status §2）。
 */
@Getter
@Setter
@TableName("payment_wsh")
@Schema(description = "支付实体")
public class Payment {
    /**
     * 主键：支付记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 订单ID：本笔支付归属的订单。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端按订单上下文写入，客户端不可指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 订单号：支付记录冗余的业务单号，便于对账查询。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值）；由服务端从订单写入，客户端不可传入；
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "order_no_wsh")
    @Schema(description = "订单号")
    private String order_no_wsh;

    /**
     * 支付流水号：业务支付单号，格式为 PAY + 16 位 UUID（来源：PaymentServiceImpl）。
     * 约束：AUTO（服务端生成 + DB varchar(100) UNIQUE）；客户端不应自由传入，
     * 重复写入由数据库唯一键兜底；DB 列可空但业务写入路径必填。
     */
    @TableField(value = "pay_no_wsh")
    @Schema(description = "支付流水号")
    private String pay_no_wsh;

    /**
     * 支付金额：本笔支付实际金额。
     * 约束：HARD（DB decimal(10,2) NOT NULL，无默认值）；由服务端按订单/补费金额计算写入，
     * 客户端不可指定；NULL 触发 1048/1364。
     */
    @TableField(value = "amount_wsh")
    @Schema(description = "金额")
    private BigDecimal amount_wsh;

    /**
     * 支付方式：注解写作"请求方法"，实际存储支付渠道。
     * 约束：LOGICAL（DB varchar(20) DEFAULT 'wechat'、无 CHECK；Service 显式 normalize）。
     * 合法值：balance/wechat/alipay（来源：PaymentServiceImpl.normalizeMethod；online 归一为 wechat，mock 拒绝）；
     * 非法值处理：Service 抛 BusinessException(400)；数据库可存任意字符串，
     * 直连改库写非法值会导致支付渠道判断错乱。
     */
    @TableField(value = "method_wsh")
    @Schema(description = "请求方法")
    private String method_wsh;

    /**
     * 支付用途：区分原预付与晚接补费，决定支付成功后如何推进订单。
     * 约束：LOGICAL（DB varchar(32) NOT NULL DEFAULT 'order'、无 CHECK）。
     * 合法值：order（原预付）/ night_overtime（晚接补费）（来源：PaymentPurpose）；
     * 非法值处理：数据库可存任意字符串，业务判断依赖 Service 白名单，未知用途不触发订单流转。
     */
    @TableField(value = "purpose_wsh")
    @Schema(description = "支付用途：order=原预付；night_overtime=晚接补费")
    private String purpose_wsh;

    /**
     * 支付状态：支付流水当前状态，无独立常量类，由支付服务内部固定值写入。
     * 约束：HARD（DB varchar(20) NOT NULL DEFAULT 'pending'，无 CHECK）+ LOGICAL（Service 字面量/CAS）。
     * 合法值：pending（待支付）/ success（支付成功）/ failed（支付失败，来源：DDL COMMENT 与前端映射）；
     * failed 在 PaymentServiceImpl 中未见任何写入证据，是否可达 UNKNOWN，待确认。
     * 非法值处理：数据库可存任意字符串，业务判断依赖 "success".equals(...) 等字面量比较，
     * 非法值走"未支付"分支不崩溃但语义错乱；客户端不可直接指定。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 支付时间：支付成功的服务端时间。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；由支付回调服务端写入，客户端不应指定；
     * 未支付时为 null，数据库可存任意时间值。
     */
    @TableField(value = "paid_at_wsh")
    @Schema(description = "支付时间")
    private LocalDateTime paid_at_wsh;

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
     * 创建时间：支付记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：支付记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
