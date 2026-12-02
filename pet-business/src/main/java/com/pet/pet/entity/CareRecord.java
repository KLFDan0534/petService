package com.pet.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 护理记录实体，映射数据库表 care_record_wsh。
 * 记录宠物在寄养服务过程中的护理操作（喂养、遛狗、喂药等）。
 * 关联订单、宠物和看护者，包含护理类型、内容描述和图片。
 * 是后续生成护理报告和结算的重要依据。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * 已知风险：CareRecordCreateRequestDTO 的 pet_id_wsh / keeper_id_wsh 由客户端提交且
 * Service 采用"请求值优先"，未与订单权威宠物/看护者做一致性校验（来源：05 交叉映射）。
 *
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Getter
@Setter
@TableName("care_record_wsh")
@Schema(description = "护理记录实体")
public class CareRecord {
    /**
     * 主键：护理记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 订单ID：护理记录归属的寄养订单，是报告与结算的关联键。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从订单上下文写入，
     * 客户端不应覆盖；NULL 触发 1048/1364。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 宠物ID：被护理的宠物。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；DTO 可提交且 Service 采用"请求值优先"，
     * 未与 order.pet_id_wsh 做一致性校验（P2 风险）；数据库可存任意 bigint。
     */
    @TableField(value = "pet_id_wsh")
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;

    /**
     * 看护者ID：执行护理操作的看护者。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；DTO 可提交且 Service 采用"请求值优先"，
     * 未与 order.keeper_id_wsh 做一致性校验（P2 风险）；数据库可存任意 bigint。
     */
    @TableField(value = "keeper_id_wsh")
    @Schema(description = "看护者ID")
    private Long keeper_id_wsh;

    /**
     * 护理类型：用于区分喂食、活动、用药等记录。
     * 约束：HARD（DB varchar(20) NOT NULL DEFAULT 'feed'，无 CHECK）。
     * 合法值：DDL COMMENT 列 feed/activity/medication/health，但实际 Controller 缺省值为
     * "photo"、Service 原样透传且无白名单；真实取值以业务代码为准，待确认（UNKNOWN）。
     * 非法值处理：数据库可存任意字符串，超长 1406，业务判断依赖 Service 白名单（当前未见）。
     */
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 护理内容：本次操作的文字描述，自由输入。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 图片URL列表：逗号分隔的护理照片地址。
     * 约束：FREE（DB varchar(2000) 可空、无 CHECK）；客户端提交后原样入库，超长 1406。
     */
    @TableField(value = "images_wsh")
    @Schema(description = "图片URL(逗号分隔)")
    private String images_wsh;

    /**
     * 护理记录时间：护理操作发生时间，用于报告排序与时间线展示。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；客户端/服务端写入后原样入库，未发现值域校验。
     */
    @TableField(value = "record_time_wsh")
    @Schema(description = "护理记录时间")
    private LocalDateTime record_time_wsh;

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
     * 创建时间：护理记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
