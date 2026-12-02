package com.pet.order.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 小费实体，映射 tip_wsh 表，记录用户对服务方的打赏。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * <p>
 * <b>已知校验缺口：</b>实体上的 {@code @DecimalMin(0.01)/@DecimalMax(10000)/@Size(max=500)}
 * 未在创建接口生效（{@code @Valid} 作用于 TipCreateRequestDTO，该 DTO 仅有 {@code @NotNull amount}），
 * Service 也无金额/长度校验；且 DB message_wsh 为 varchar(200)，比实体的 500 更严，
 * 300~500 字符留言会在 DB 层截断或报错（来源：05-cross-evidence X-11）。
 */
@Getter
@Setter
@TableName("tip_wsh")
@Schema(description = "小费实体")
public class Tip {
    /**
     * 主键：打赏记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 订单ID：打赏关联的订单。
     * 约束：HARD（DB bigint NOT NULL；Java @NotNull 仅在 DTO 上 @Valid 时返回 400）；
     * 由客户端在打赏请求中提交，NULL 触发 1048/1364。
     */
    @NotNull(message = "orderId cannot be empty")
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 发送方用户ID：打赏人账号，由服务端从登录态写入。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；客户端不可指定；NULL 触发 1048/1364。
     */
    @TableField(value = "from_user_id_wsh")
    @Schema(description = "发送方用户ID")
    private Long from_user_id_wsh;

    /**
     * 接收方用户ID：打赏收益人账号（通常为看护者）。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端按订单分配关系派生写入，
     * 客户端不可指定；NULL 触发 1048/1364。
     */
    @TableField(value = "to_user_id_wsh")
    @Schema(description = "接收方用户ID")
    private Long to_user_id_wsh;

    /**
     * 打赏金额：实体声明合法区间 0.01~10000。
     * 约束：HARD（DB decimal(10,2) NOT NULL；Java @NotNull/@DecimalMin/@DecimalMax 在实体上，
     * 但创建 DTO 仅 @NotNull，API 层上下限未生效）。
     * 非法值处理：超范围值可能原样入库（Service 无校验），数据库无 CHECK；
     * 客户端可传金额，但上下限目前不可信，待修复。
     */
    @NotNull(message = "Tip amount cannot be empty")
    @DecimalMin(value = "0.01", message = "Tip amount must be greater than 0")
    @DecimalMax(value = "10000", message = "Tip amount cannot exceed 10000")
    @TableField(value = "amount_wsh")
    @Schema(description = "金额")
    private BigDecimal amount_wsh;

    /**
     * 打赏留言：自由文本。
     * 约束：HARD（DB varchar(200) 可空，比实体 {@code @Size(max=500)} 更严）+ FREE（无枚举）；
     * 客户端可提交，超过 200 字符会在 DB 层截断/报错，API 层 500 上限当前不生效。
     */
    @Size(max = 500, message = "Tip message cannot exceed 500 characters")
    @TableField(value = "message_wsh")
    @Schema(description = "留言")
    private String message_wsh;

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
     * 创建时间：打赏记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
