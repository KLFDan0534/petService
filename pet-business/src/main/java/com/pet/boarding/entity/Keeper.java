package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 看护者（Keeper）实体，映射 keeper_wsh 表。
 * <p>
 * 看护者是实际提供宠物寄养服务的个体，隶属于某个商家（Merchant）。
 * 每个看护者与一个用户账号关联，系统通过角色（KEEPER）控制操作权限。
 * <p>
 * <b>状态流转：</b>
 * <ul>
 *   <li>入驻申请：KEEPER_PENDING（待审核）→ KEEPER_ACTIVE（已通过）/ KEEPER_REJECTED（已驳回）</li>
 *   <li>在职状态：KEEPER_ACTIVE（在线）↔ KEEPER_OFFLINE（离线）| KEEPER_BUSY（忙碌）</li>
 *   <li>离职状态：KEEPER_RESIGNED（辞职）/ KEEPER_TERMINATED（解雇）</li>
 * </ul>
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * <p>
 * <b>P0 风险（未修复）：</b>权威 DDL 中 keeper_wsh.price_per_day_wsh 为
 * {@code DECIMAL(10,2) NOT NULL} 且无默认值，但本类未映射该列；新建看护者走
 * MyBatis-Plus insert() 时 INSERT 不含该列，严格模式下触发 1364（Field doesn't have a default value）。
 * 初始化脚本库无此列，故两套环境行为不同。该风险已在交叉复核中确认，非迁移文件可推翻。
 *
 * @author: wsh
 */
@Getter
@Setter
@TableName("keeper_wsh")
@Schema(description = "看护者实体")
public class Keeper {
    /**
     * 主键：看护者记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 商家ID：看护者隶属的商家，决定归属与可服务范围。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从入驻上下文写入，客户端不可传入；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "merchant_id_wsh")
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /**
     * 用户ID：看护者关联的系统账号，用于登录与角色鉴权。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端在入驻时关联，客户端不可传入；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 看护者姓名：对外展示的名称。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值）；由客户端在入驻/更新请求中提交并经 Service 写入，
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "name_wsh")
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 联系电话：看护者手机号，数据库只存字符串不做格式校验。
     * 约束：SOFT（DB varchar(20) 可空、无 CHECK）；客户端可提交，Service 原样写入并在 VO 明文展示，
     * 数据库可存任意值，未发现值域校验。
     */
    @TableField(value = "phone_wsh")
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 头像URL：看护者头像地址。
     * 约束：SOFT（DB varchar(500) 可空、无 CHECK）；客户端可提交并原样入库，超长 1406。
     */
    @TableField(value = "avatar_wsh")
    @Schema(description = "头像URL")
    private String avatar_wsh;

    /**
     * 从业年限：看护者经验年数，用于展示与筛选。
     * 约束：HARD（DB int DEFAULT '0'，无 CHECK）；由客户端业务请求提交并原样写入，
     * 数据库可存任意整数，超出范围及 NULL 处理以 Service 为准。
     */
    @TableField(value = "experience_years_wsh")
    @Schema(description = "从业经验年数")
    private Integer experience_years_wsh;

    /**
     * 综合评分：看护者服务评分，DB 精度 decimal(3,2)，默认 5.00。
     * 约束：HARD（DB decimal(3,2) DEFAULT '5.00'）；由评价/统计服务写入，客户端不应直接指定，
     * NULL 触发 1048/1364，类型不符由 DB 报错。
     */
    @TableField(value = "rating_wsh")
    @Schema(description = "评分")
    private BigDecimal rating_wsh;

    /**
     * 完成率：订单完成比例，DB 精度 decimal(5,2)，默认 100.00。
     * 约束：HARD（DB decimal(5,2) DEFAULT '100.00'）；由统计服务写入，客户端不应直接指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "completion_rate_wsh")
    @Schema(description = "完成率")
    private BigDecimal completion_rate_wsh;

    /**
     * 投诉率：投诉占比，DB 精度 decimal(5,2)，默认 0.00。
     * 约束：HARD（DB decimal(5,2) DEFAULT '0.00'）；由统计服务写入，客户端不应直接指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "complaint_rate_wsh")
    @Schema(description = "投诉率")
    private BigDecimal complaint_rate_wsh;

    /**
     * 最大接待数：看护者同时可接待的宠物数量上限，用于容量校验。
     * 约束：HARD（DB int DEFAULT '5'）；由商家/看护者配置，Service 据此做容量判断，
     * 数据库无 CHECK 可存任意整数。
     */
    @TableField(value = "max_pets_wsh")
    @Schema(description = "最大可接待宠物数")
    private Integer max_pets_wsh;

    /**
     * 当前接待数：看护者当前在养宠物数量，随订单流转增减。
     * 约束：HARD（DB int DEFAULT '0'）；由订单/容量服务维护，客户端不应直接指定，
     * 数据库无 CHECK 可存任意整数。
     */
    @TableField(value = "current_pets_wsh")
    @Schema(description = "当前已接待宠物数")
    private Integer current_pets_wsh;

    /**
     * 个人简介：看护者自我介绍文本，自由输入。
     * 约束：FREE（DB text，无 CHECK、无长度约束）；客户端可提交并原样入库，
     * 超长受 text 类型上限限制。
     */
    @TableField(value = "bio_wsh")
    @Schema(description = "个人简介")
    private String bio_wsh;

    /**
     * 看护者状态：融合审核、在职与在线语义的单一状态字段。
     * 约束：LOGICAL（DB tinyint DEFAULT '1'、无 CHECK；写入有目标值/当前态白名单）。
     * 合法值：0-待审核、1-通过可接单、2-拒绝、3-离线、4-忙碌、5-辞职、6-解雇
     * （来源：StatusCode.KEEPER_*；KEEPER_BOOKABLE_STATUSES=[1,3,4]）。
     * 非法值处理：管理端接口抛 400；数据库可存任意整数，直连改库写非法值会导致不可接单，
     * 前端因缺 5/6 映射会误显示为"已通过"。注意 DDL COMMENT '0-offline 1-online' 已过时，
     * 与 Java 语义冲突；KeeperUpdateRequestDTO 暴露该字段但 Update 服务当前忽略（回归风险）。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 离线来源：0-店铺同步/系统 1-看护员主动离线。
     * <p>
     * 用于保留"关店同步看护员离线"语义的同时，禁止店铺开门同步覆盖看护员主动设置的离线状态
     * （主动离线看护员依然可接未来预约，仅不恢复实时在线展示）。
     */
    @TableField(value = "offline_source_wsh")
    @Schema(description = "离线来源: 0-店铺同步/系统 1-看护员主动离线")
    private Integer offline_source_wsh;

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
     * 创建时间：看护者记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：看护者记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
