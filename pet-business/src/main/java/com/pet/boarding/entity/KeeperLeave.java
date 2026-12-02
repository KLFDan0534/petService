package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 看护者休假（KeeperLeave）实体，映射 keeper_leave_wsh 表。
 * <p>
 * 由商家为其旗下的看护者设置休假安排。休假以日期范围表示（开始日期 ~ 结束日期），
 * 支持跨天休假。休假期间看护者不能签到打卡和接单。
 * 系统提供日期重叠检测，防止同一看护者在同一时间段被重复设置休假。
 * 记录中保存了创建人（商家用户ID），便于审计。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 *
 * @author: wsh
 */
@Getter
@Setter
@TableName("keeper_leave_wsh")
@Schema(description = "看护者请假实体")
public class KeeperLeave {
    /**
     * 主键：休假记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 看护者ID：休假所属的看护者，与日期范围共同用于重叠检测。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从商家选择的看护者写入，
     * 客户端不应覆盖；NULL 触发 1048/1364。
     */
    @Schema(description = "看护者ID")
    private Long keeper_id_wsh;

    /**
     * 商家ID：设置休假的商家，用于数据归属与权限校验。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从登录态派生，客户端不可传入；
     * NULL 触发 1048/1364。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /**
     * 开始日期：休假起始日（含）。
     * 约束：HARD（DB date NOT NULL）；由客户端在休假请求中提交，Service 做日期重叠校验后写入；
     * NULL 触发 1048/1364，日期顺序以 Service 判断为准。
     */
    @Schema(description = "开始日期")
    private LocalDate start_date_wsh;

    /**
     * 结束日期：休假截止日（含），支持跨天。
     * 约束：HARD（DB date NOT NULL）；由客户端在休假请求中提交，Service 做日期重叠校验后写入；
     * NULL 触发 1048/1364。
     */
    @Schema(description = "结束日期")
    private LocalDate end_date_wsh;

    /**
     * 休假原因：自由文本，供商家与看护者留痕。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；客户端提交后原样入库，超长 1406。
     */
    @Schema(description = "原因")
    private String reason_wsh;

    /**
     * 审批状态：休假申请的审批进度。
     * 约束：HARD（DB varchar(20) NOT NULL DEFAULT 'pending'）+ LOGICAL（Service 前置态判断）。
     * 合法值：pending/approved/rejected（来源：DDL COMMENT + KeeperLeaveServiceImpl 审批分支）；
     * 审批仅允许 pending → approved/rejected（来源：Service if 判断）。
     * 非法值处理：数据库可存任意字符串，业务判断依赖 Service 前置态白名单，非 pending 不可审批；
     * 具体新增取值以业务代码为准，待确认。
     */
    @Schema(description = "审批状态 pending/approved/rejected")
    private String status_wsh;

    /**
     * 创建人：设置该休假的商家用户ID，用于审计追溯。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端从登录态写入，客户端不应指定，
     * 未发现值域校验。
     */
    @Schema(description = "创建人")
    private Long created_by_wsh;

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
     * 创建时间：休假记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：休假记录最后更新的服务端时间（如审批状态变更）。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
