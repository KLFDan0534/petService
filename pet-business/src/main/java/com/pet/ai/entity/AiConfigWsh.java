package com.pet.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI 大模型配置实体，映射 {@code ai_config_wsh} 表。
 * <p>管理员在后台维护多套 AI 配置，按用途（agent=智能下单/AI助手、cs=智能客服）各启用一套。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 用途、密钥与启用状态等由服务端校验后写入，且本实体含敏感凭据（api_key），不应随响应下发。
 */
@Getter
@Setter
@TableName("ai_config_wsh")
@Schema(description = "AI 配置实体")
public class AiConfigWsh {

    /** 配置用途：智能下单/AI助手 */
    public static final String USAGE_AGENT = "agent";
    /** 配置用途：智能客服 */
    public static final String USAGE_CS = "cs";

    /**
     * 配置ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 配置名称。
     * 约束类型：HARD（DB varchar(100) NOT NULL，无默认值）。
     * 数据来源：管理员在后台填写；超长或为 NULL 被数据库拒绝。
     */
    @TableField("name_wsh")
    @Schema(description = "配置名称")
    private String name_wsh;

    /**
     * 配置用途，决定该配置供哪条 AI 链路使用。
     * 合法值：agent（智能下单/AI助手，来源：USAGE_AGENT）、cs（智能客服，来源：USAGE_CS）。
     * 约束类型：LOGICAL——Service 显式校验，非法值抛 BusinessException(400)；DB varchar(20) NOT NULL，无 CHECK。
     * 数据来源：管理员指定并经服务端校验；客户端不能绕过校验写入其他值。
     */
    @TableField("usage_wsh")
    @Schema(description = "用途: agent / cs")
    private String usage_wsh;

    /**
     * OpenAI 兼容 API 基础地址，不含 {@code /chat/completions} 路径。
     * 约束类型：HARD（权威 DDL varchar(255) NOT NULL，无默认值）。
     * 数据来源：管理员在后台填写；客户端不应直接修改。
     */
    @TableField("endpoint_wsh")
    @Schema(description = "OpenAI 兼容 API 基础地址")
    private String endpoint_wsh;

    /**
     * 第三方大模型 API Key（敏感凭据）。
     * 约束类型：HARD（权威 DDL varchar(255) NOT NULL，无默认值）。
     * 数据来源：管理员在后台配置；不应通过普通实体接口下发给客户端。
     */
    @TableField("api_key_wsh")
    @Schema(description = "API Key")
    private String api_key_wsh;

    /**
     * 调用的模型名称。
     * 约束类型：HARD（DB varchar(100) NOT NULL，无默认值）。
     * 数据来源：管理员在后台填写；客户端不应直接修改。
     */
    @TableField("model_wsh")
    @Schema(description = "模型名")
    private String model_wsh;

    /**
     * 单次请求的最大 Token 数。
     * 约束类型：HARD（DB int NOT NULL，默认 8192）。
     * 数据来源：管理员在后台填写；客户端不应直接修改。
     */
    @TableField("max_tokens_wsh")
    @Schema(description = "最大 Token 数")
    private Integer max_tokens_wsh;

    /**
     * 采样温度，影响模型输出的随机性。
     * 约束类型：HARD（权威 DDL decimal(3,1) NOT NULL，默认 1.0）。
     * 数据来源：管理员在后台填写；客户端不应直接修改。
     */
    @TableField("temperature_wsh")
    @Schema(description = "温度")
    private BigDecimal temperature_wsh;

    /**
     * 是否启用：1=启用、0=停用；同一用途最多只允许一条启用配置。
     * 约束类型：HARD（DB tinyint NOT NULL，默认 0，无 CHECK）。
     * 数据来源：管理员在后台切换并由服务端保证同用途唯一启用；客户端不应直接写入。
     */
    @TableField("enabled_wsh")
    @Schema(description = "是否启用（同用途最多一条）")
    private Integer enabled_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可直接修改。
     */
    @TableLogic
    @TableField("deleted_wsh")
    @Schema(description = "逻辑删除")
    private Integer deleted_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = com.baomidou.mybatisplus.annotation.FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(value = "updated_at_wsh", fill = com.baomidou.mybatisplus.annotation.FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}