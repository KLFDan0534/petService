package com.pet.membership.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Membership purchase or renewal order entity.
 * Records the order number, user, selected plan, payment amount and method,
 * order status lifecycle (pending -&gt; paid / cancelled), and the membership
 * period this order covers. A plan snapshot is stored for historical reference.
 * <p>映射数据库表 {@code membership_order_wsh}。状态合法值另含 refunded（DDL 与白名单中有，
 * 未见写入分支证据，来源：04-status.md §11.2）。注意：持久化映射只说明字段与数据库列对应，
 * 并不代表这些字段可由前端直接修改；订单号与状态由服务端生成和白名单校验后写入。</p>
 */
@Getter
@Setter
@TableName("membership_order_wsh")
@Schema(description = "会员购买与续费订单")
public class MembershipOrder {

    /**
     * 订单ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    private Long id_wsh;

    /**
     * 会员订单号，由 MembershipOrderServiceImpl 按规则生成（来源：01-entity.md §三），DB 建有唯一约束。
     * 约束类型：AUTO（DB varchar(50) NOT NULL）。
     * 数据来源：服务端生成；客户端不应自由传入，重复时由唯一约束兜底。
     */
    private String order_no_wsh;

    /**
     * 下单用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人下单。
     */
    private Long user_id_wsh;

    /**
     * 购买的套餐ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：客户端选择，服务端校验套餐可用性后写入。
     */
    private Long plan_id_wsh;

    /**
     * 套餐编码快照。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端从套餐派生写入。
     */
    private String plan_code_wsh;

    /**
     * 订单支付金额。
     * 约束类型：HARD（DB decimal(10,2) NOT NULL，无默认值）。
     * 数据来源：服务端按套餐价格计算；客户端不应直接指定。
     */
    private BigDecimal amount_wsh;

    /**
     * 支付方式，权威 DDL 默认 balance（余额支付）。具体取值以业务代码为准，待确认。
     * 约束类型：HARD（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：客户端选择并经服务端校验后写入。
     */
    private String pay_method_wsh;

    /**
     * 订单状态：pending（待支付）/ paid（已支付）/ cancelled（已取消）/ refunded（已退款）。
     * 来源：MembershipOrderServiceImpl 私有常量 normalizeStatusOrNull 白名单（04-status.md §11.2），DB 默认 pending。
     * 其中 refunded 仅见于白名单与 DDL，无写入分支证据（UNKNOWN）。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）——写入目标值有白名单校验，非法值抛 400。
     * 数据来源：服务端支付/取消流程写入；客户端不应直接指定状态。
     */
    private String status_wsh;

    /**
     * 支付时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端支付成功时写入；客户端不应指定。
     */
    private LocalDateTime paid_at_wsh;

    /**
     * 本次会员生效时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端支付成功后按套餐时长计算写入。
     */
    private LocalDateTime membership_start_at_wsh;

    /**
     * 本次会员到期时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端按套餐时长计算写入；客户端不应指定。
     */
    private LocalDateTime membership_end_at_wsh;

    /**
     * 幂等请求ID，是客户端可指定的幂等键（来源：05-cross-evidence.md X-14）。
     * 约束类型：SOFT（DB varchar(120)，可空，无 CHECK；DB 对 order_no/request_id 建有唯一约束）。
     * 数据来源：客户端下单时传入，服务端据此防重复创建；重复值由唯一约束兜底。
     */
    private String request_id_wsh;

    /**
     * 下单时的套餐快照 JSON，供历史追溯。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端从套餐生成；客户端不应直接构造。
     */
    private String plan_snapshot_wsh;

    /**
     * 订单备注。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：客户端下单时填写。
     */
    private String remark_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    private Integer deleted_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updated_at_wsh;
}
