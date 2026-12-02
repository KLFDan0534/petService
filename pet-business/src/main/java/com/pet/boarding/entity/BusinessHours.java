package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.time.LocalTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商家营业时间（BusinessHours）实体，映射 business_hours_wsh 表。
 * <p>
 * 存储商家一周每天的营业时间配置，支持设置营业时段（开门/关门时间）和全天休息标记。
 * 营业时间配置在自动模式下（MODE_AUTO）决定了店铺的实时营业状态。
 * 如果某天标记为休息（is_closed = 1），则当天店铺自动关闭。
 * 支持跨天营业（如 22:00 开门到次日 02:00 关门）。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * 权威 DDL 以 (merchant_id_wsh, day_of_week_wsh) 为唯一键，初始化脚本库存在列类型/索引漂移。
 *
 * @author: wsh
 */
@Getter
@Setter
@TableName("business_hours_wsh")
@Schema(description = "营业时间实体")
public class BusinessHours {
    /**
     * 主键：营业时间配置记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 商家ID：标识营业时间配置归属的商家。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从登录态/所属商家写入，
     * 客户端不可传入；NULL 触发 1048/1364。
     */
    @TableField(value = "merchant_id_wsh")
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /**
     * 星期几：营业配置对应的星期，1-7。
     * 约束：HARD（权威 DDL 为 tinyint NOT NULL，初始化脚本库为 int，存在漂移）；
     * 合法值 1..7（来源：DDL COMMENT），数据库无 CHECK 可存任意整数，业务判断依赖 Service；
     * 与 merchant_id 组成唯一键，重复配置触发唯一键冲突。
     */
    @TableField(value = "day_of_week_wsh")
    @Schema(description = "星期几")
    private Integer day_of_week_wsh;

    /**
     * 营业开始时间：当天开门时刻，支持跨天营业。
     * 约束：HARD（权威 DDL 为 time NOT NULL，初始化脚本库可空，存在漂移）；
     * 由客户端/商家配置经 Service 写入；NULL 触发 1048/1364。
     */
    @TableField(value = "open_time_wsh")
    @Schema(description = "营业开始时间")
    private LocalTime open_time_wsh;

    /**
     * 营业结束时间：当天关门时刻。
     * 约束：HARD（权威 DDL 为 time NOT NULL，初始化脚本库可空，存在漂移）；
     * 由客户端/商家配置经 Service 写入；NULL 触发 1048/1364。
     */
    @TableField(value = "close_time_wsh")
    @Schema(description = "营业结束时间")
    private LocalTime close_time_wsh;

    /**
     * 是否休息：1 表示当天全天休息，自动模式下店铺直接关闭。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '0'，无 CHECK）；合法值 0/1（来源：DDL COMMENT），
     * 数据库可存任意整数，业务判断依赖 Service；由商家配置写入。
     */
    @TableField(value = "is_closed_wsh")
    @Schema(description = "是否休息")
    private Integer is_closed_wsh;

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
     * 创建时间：营业时间配置创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：营业时间配置最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
