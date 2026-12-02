package com.pet.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 宠物实体，映射数据库表 pet_wsh。
 * 包含宠物的基础信息（名称、类型、品种、年龄、体重、性别）、
 * 健康状态（绝育、疫苗）、外观（头像）和个性化信息（描述、过敏、习惯）。
 * 通过 owner_id 关联宠物主人（User 表），支持逻辑删除。
 * 本表无业务状态字段，只有 deleted_wsh 软删标记。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 *
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Getter
@Setter
@TableName("pet_wsh")
@Schema(description = "宠物实体")
public class Pet {
    /**
     * 主键：宠物记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 宠物主用户ID：宠物归属账号，用于数据隔离与下单校验。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从登录 token 覆盖写入，
     * 即使请求 DTO 携带同名字段也会被覆盖（PetController）；客户端不可指定；NULL 触发 1048/1364。
     */
    @TableField(value = "owner_id_wsh")
    @Schema(description = "宠物主用户ID")
    private Long owner_id_wsh;

    /**
     * 宠物名称：对外展示名。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值；Java @NotBlank 在 DTO 上 @Valid 时返回 400）；
     * 由客户端业务请求提交并经 Service 写入；NULL 触发 1048/1364，超长 1406。
     */
    @NotBlank(message = "宠物名称不能为空")
    @TableField(value = "name_wsh")
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 宠物类型：DDL COMMENT 为 dog/cat/other。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值；Java @NotBlank 在 DTO 上 @Valid 时返回 400）。
     * 合法值：DDL 注释 dog/cat/other；Service 原样透传请求值且未见白名单，
     * 数据库无 CHECK 可存任意字符串，真实取值以业务代码为准，待确认。
     */
    @NotBlank(message = "宠物类型不能为空")
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 品种：宠物具体品种文本。
     * 约束：SOFT（DB varchar(100) 可空、无 CHECK）；客户端提交后原样入库，超长 1406。
     */
    @TableField(value = "breed_wsh")
    @Schema(description = "品种")
    private String breed_wsh;

    /**
     * 年龄：宠物年龄（岁）。
     * 约束：HARD（DB int 可空；Java @Positive 在 DTO 上 @Valid 时返回 400）；
     * 数据库无 CHECK 可存任意整数，未加 @Valid 的路径原样入库；由客户端提交。
     */
    @Positive(message = "年龄必须为正数")
    @TableField(value = "age_wsh")
    @Schema(description = "年龄")
    private Integer age_wsh;

    /**
     * 体重：宠物体重（kg）。
     * 约束：HARD（DB decimal(10,2) 可空；Java @Positive 在 DTO 上 @Valid 时返回 400）；
     * 数据库无 CHECK 可存任意数值，未加 @Valid 的路径原样入库；由客户端提交。
     */
    @Positive(message = "体重必须为正数")
    @TableField(value = "weight_wsh")
    @Schema(description = "体重(kg)")
    private BigDecimal weight_wsh;

    /**
     * 性别：0-雌 1-雄（DDL COMMENT '0-female 1-male'）。
     * 约束：SOFT（DB tinyint 可空、无 CHECK）；客户端提交后原样写入，
     * 数据库可存任意整数，未发现 Service 白名单校验。
     */
    @TableField(value = "gender_wsh")
    @Schema(description = "性别")
    private Integer gender_wsh;

    /**
     * 是否绝育：0-否 1-是。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '0'，无 CHECK）；数据库可存任意整数，
     * 业务判断依赖 Service 对 1 的判断；由客户端提交。
     */
    @TableField(value = "sterilized_wsh")
    @Schema(description = "是否绝育")
    private Integer sterilized_wsh;

    /**
     * 是否已接种疫苗：0-否 1-是。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '0'，无 CHECK）；数据库可存任意整数，
     * 业务判断依赖 Service 对 1 的判断；由客户端提交。
     */
    @TableField(value = "vaccinated_wsh")
    @Schema(description = "是否已接种疫苗")
    private Integer vaccinated_wsh;

    /**
     * 头像URL：宠物照片地址。
     * 约束：SOFT（DB varchar(500) 可空、无 CHECK）；客户端提交后原样入库，超长 1406。
     */
    @TableField(value = "avatar_wsh")
    @Schema(description = "头像URL")
    private String avatar_wsh;

    /**
     * 宠物描述：性格、外观等自由文本。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "description_wsh")
    @Schema(description = "描述")
    private String description_wsh;

    /**
     * 过敏信息：用药/食物过敏史，自由文本。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "allergies_wsh")
    @Schema(description = "过敏信息")
    private String allergies_wsh;

    /**
     * 生活习惯：饲养习惯说明，自由文本。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "habits_wsh")
    @Schema(description = "生活习惯")
    private String habits_wsh;

    /**
     * 宠物主姓名：列表展示用的冗余字段，不落库。
     * 约束：FREE（{@code @TableField(exist=false)} 非持久化字段，无 DB 强制）；
     * 来源 UNKNOWN：已查 Pet.java 与 PetServiceImpl.java，实体字段无赋值点
     * （同名设置只发生在 DTO）；客户端不可直接写入实体，具体取值以业务代码为准，待确认。
     */
    @TableField(exist = false)
    @Schema(description = "宠物主姓名")
    private String owner_name_wsh;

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
     * 创建时间：宠物记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：宠物记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
