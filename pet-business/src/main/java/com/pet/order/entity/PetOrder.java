package com.pet.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 宠物寄养订单实体，映射 pet_order_wsh 表，是下单、履约、计价与结算的核心载体。
 * <p>
 * 字段大致分为：参与方与订单标识、服务日期与下单时服务快照、各层金额与优惠、状态与流转证据、
 * 交接/接宠/送达/接收过程留痕、晚接补费冻结信息、辅助字段与审计字段。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * <p>
 * <b>计价快照：</b>billing_unit_wsh / quantity_wsh / unit_price_wsh / duration_minutes_wsh
 * 是下单时从服务项目冻结的快照，与 total_amount_wsh / final_amount_wsh 共同构成本单计价权威；
 * 后续服务项目调价不得影响历史订单（来源：OrderServiceImpl 下单覆盖逻辑）。
 * <p>
 * <b>创建方式：</b>下单走 BeanUtils.copyProperties 全量拷贝，但 order_no/owner_id/merchant_id/
 * billing_unit/quantity/unit_price/duration_minutes/status 等均由 Service 显式覆盖；
 * 当前 OrderCreateRequestDTO 不含 id/status/created_at 等自动字段，客户端无法覆盖这些字段，
 * 属未来回归风险而非当前漏洞（来源：05-cross-evidence X-05 降级结论）。
 * DTO 的 skip_distance_check_wsh 已被 Service 显式弃用（来源：05-cross-mapping-a）。
 */
@Getter
@Setter
@TableName("pet_order_wsh")
@Schema(description = "宠物订单实体")
public class PetOrder {

    /**
     * 主键：订单唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 订单号：业务单号，格式为 ORD + yyyyMMdd + 8 位 UUID（来源：OrderServiceImpl）。
     * 约束：AUTO（服务端生成 + DB varchar(50) NOT NULL + UNIQUE）；客户端不可传入，
     * 下单时由 Service 覆盖；重复触发唯一键冲突，NULL 触发 1048/1364。
     */
    @TableField(value = "order_no_wsh")
    @Schema(description = "订单号")
    private String order_no_wsh;

    /**
     * 宠物主用户ID：下单人，决定订单归属与可见范围。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从登录 token 覆盖写入，
     * 客户端传入值会被覆盖；NULL 触发 1048/1364。
     */
    @TableField(value = "owner_id_wsh")
    @Schema(description = "宠物主用户ID")
    private Long owner_id_wsh;

    /**
     * 宠物ID：本单寄养的宠物。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端按宠物归属校验后写入，
     * 客户端不可绕过校验指定；NULL 触发 1048/1364。
     */
    @TableField(value = "pet_id_wsh")
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;

    /**
     * 看护者ID：实际服务负责人；null 表示待分配（抢单/指派/超时自动分配）。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由抢单/指派/自动分配流程写入，
     * 数据库可存任意 bigint，分配合法性依赖 Service 判断。
     */
    @TableField(value = "keeper_id_wsh")
    @Schema(description = "看护者ID")
    private Long keeper_id_wsh;

    /**
     * 商家ID：订单归属商家，决定结算对象。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从服务项派生覆盖写入，
     * 客户端传入值不会生效（来源：05-cross-evidence X-05）；NULL 触发 1048/1364。
     */
    @TableField(value = "merchant_id_wsh")
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /**
     * 服务项目ID：下单选择的服务，决定计费快照来源。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；客户端可提交，但须经 Service 的
     * loadBookableService() 校验（上架、可预约、商家匹配）；校验失败时不入库。
     */
    @TableField(value = "service_id_wsh")
    @Schema(description = "服务项目ID")
    private Long service_id_wsh;

    /**
     * 开始日期：寄养服务起始日（含）。
     * 约束：HARD（DB date NOT NULL，无默认值）；由客户端下单请求提交并经 Service 校验写入，
     * NULL 触发 1048/1364，日期合法性（不早于今日、不早于结束日期）依赖 Service 判断。
     */
    @TableField(value = "start_date_wsh")
    @Schema(description = "开始日期")
    private LocalDate start_date_wsh;

    /**
     * 结束日期：寄养服务截止日（含）。
     * 约束：HARD（DB date NOT NULL，无默认值）；由客户端下单请求提交并经 Service 校验写入，
     * NULL 触发 1048/1364。
     */
    @TableField(value = "end_date_wsh")
    @Schema(description = "结束日期")
    private LocalDate end_date_wsh;

    /**
     * 计费单位：下单时从服务项目冻结的单位快照，是本单计价权威之一。
     * 约束：LOGICAL（DB varchar(20) 可空、无 CHECK；Service 显式赋值/校验）。
     * 合法值：night/session/hour（来源：BookingUnit；旧值 day/boarding 被拒绝）；
     * 非法值处理：Service 抛 BusinessException(400)；数据库可存任意字符串，
     * 历史订单可能保留已确认的遗留快照值。客户端不可覆盖，Service 按下单逻辑写入。
     */
    @TableField(value = "billing_unit_wsh")
    @Schema(description = "计费单位（下单时服务单位快照：night/session/hour）")
    private String billing_unit_wsh;

    /**
     * 计费数量：下单时冻结的计费单位数，night=夜数、session=1、hour=槽位数。
     * 约束：HARD（DB int DEFAULT '1'，无 CHECK）；由服务端按下单日期/槽位计算并覆盖请求值，
     * 客户端不可指定；数据库可存任意整数，计算逻辑以 Service 为准。
     */
    @TableField(value = "quantity_wsh")
    @Schema(description = "计费数量（night=夜数；session=1；hour=槽位数）")
    private Integer quantity_wsh;

    /**
     * 单价快照：下单时冻结的每计费单位价格，是本单计价权威。
     * 约束：SOFT（DB decimal(10,2) 可空、无 CHECK）+ 服务端冻结值；由服务端从服务项目 price_wsh
     * 取快照并覆盖请求值，客户端不可指定，后续服务项目调价不影响本单。
     * 数据库可存任意数值，未发现 Service 对取值做白名单校验。
     */
    @TableField(value = "unit_price_wsh")
    @Schema(description = "单价（下单时服务单价快照，计价权威）")
    private BigDecimal unit_price_wsh;

    /**
     * 单次服务时长快照：下单时冻结的每单位分钟数，是本单计价权威之一。
     * 约束：SOFT（DB int 可空、无 CHECK）+ 服务端冻结值；由服务端从服务项目 duration_minutes_wsh
     * 取快照并覆盖请求值，客户端不可指定，后续服务项目修改时长不影响本单。
     */
    @TableField(value = "duration_minutes_wsh")
    @Schema(description = "单次服务时长（分钟，下单时服务时长快照）")
    private Integer duration_minutes_wsh;

    /**
     * 总金额：优惠前的订单应付总额，由计价服务按计费快照计算。
     * 约束：HARD（DB decimal(10,2) NOT NULL，无默认值）；由服务端计算写入，客户端不可指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "total_amount_wsh")
    @Schema(description = "总金额")
    private BigDecimal total_amount_wsh;

    /**
     * 折扣金额：订单级折扣，参与最终金额计算。
     * 约束：HARD（DB decimal(10,2) DEFAULT '0.00'，无 CHECK）；由服务端计算写入，
     * 客户端不应直接指定；数据库可存任意数值。
     */
    @TableField(value = "discount_wsh")
    @Schema(description = "折扣金额")
    private BigDecimal discount_wsh;

    /**
     * 优惠券ID：本单使用的优惠券实例。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；客户端可提交券ID，由 Service 校验可用性后写入，
     * 校验失败不入库；数据库可存任意 bigint。
     */
    @TableField(value = "coupon_id_wsh")
    @Schema(description = "优惠券ID")
    private Long coupon_id_wsh;

    /**
     * 优惠券模板ID：券所属模板，用于统计与规则追溯。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端按优惠券实例派生写入，客户端不应指定。
     */
    @TableField(value = "coupon_template_id_wsh")
    @Schema(description = "优惠券模板ID")
    private Long coupon_template_id_wsh;

    /**
     * 优惠券抵扣金额：优惠券实际抵扣数额，参与最终金额计算。
     * 约束：HARD（DB decimal(10,2) DEFAULT '0.00'，无 CHECK）；由服务端计算写入，
     * 客户端不应直接指定；数据库可存任意数值。
     */
    @TableField(value = "coupon_discount_wsh")
    @Schema(description = "优惠券抵扣金额")
    private BigDecimal coupon_discount_wsh;

    /**
     * 会员ID：本单关联的会员记录。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端按用户会员资格派生写入，
     * 客户端不应指定；数据库可存任意 bigint。
     */
    @TableField(value = "membership_id_wsh")
    @Schema(description = "会员ID")
    private Long membership_id_wsh;

    /**
     * 会员套餐ID：会员所属套餐，用于权益追溯。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端派生写入，客户端不应指定。
     */
    @TableField(value = "membership_plan_id_wsh")
    @Schema(description = "会员套餐ID")
    private Long membership_plan_id_wsh;

    /**
     * 会员折扣金额：会员权益实际抵扣数额，参与最终金额计算。
     * 约束：HARD（DB decimal(10,2) DEFAULT '0.00'，无 CHECK）；由服务端计算写入，
     * 客户端不应直接指定；数据库可存任意数值。
     */
    @TableField(value = "membership_discount_wsh")
    @Schema(description = "会员折扣金额")
    private BigDecimal membership_discount_wsh;

    /**
     * 会员权益快照：下单时冻结的会员权益 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入，
     * 超长受 text 类型上限限制。
     */
    @TableField(value = "membership_snapshot_wsh")
    @Schema(description = "会员权益快照")
    private String membership_snapshot_wsh;

    /**
     * 平台补贴金额：平台承担的补贴，参与结算金额计算。
     * 约束：HARD（DB decimal(10,2) DEFAULT '0.00'，无 CHECK）；由服务端计算写入，
     * 客户端不可指定；数据库可存任意数值。
     */
    @TableField(value = "platform_subsidy_wsh")
    @Schema(description = "平台补贴金额")
    private BigDecimal platform_subsidy_wsh;

    /**
     * 结算金额：商家最终可得金额，由服务端按优惠/补贴计算。
     * 约束：SOFT（DB decimal(10,2) 可空、无 CHECK）；由服务端计算写入，客户端不应指定；
     * 数据库可存任意数值。
     */
    @TableField(value = "settlement_amount_wsh")
    @Schema(description = "结算金额")
    private BigDecimal settlement_amount_wsh;

    /**
     * 促销快照：下单时冻结的促销信息 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入。
     */
    @TableField(value = "promotion_snapshot_wsh")
    @Schema(description = "促销快照")
    private String promotion_snapshot_wsh;

    /**
     * 最终支付金额：用户实际应付金额，由计价与优惠链路计算。
     * 约束：HARD（DB decimal(10,2) NOT NULL，无默认值）；由服务端计算写入，客户端不可指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "final_amount_wsh")
    @Schema(description = "最终支付金额")
    private BigDecimal final_amount_wsh;

    /**
     * 订单状态：寄养订单的生命周期状态。
     * 约束：LOGICAL（DB varchar(20) DEFAULT 'pending'、无 CHECK；写入依赖 OrderStatus 常量白名单 +
     * Service 前置态/CAS）。
     * 合法值：pending/paid/confirmed/received/in_progress/completed/cancelled/refunding/refunded
     * （来源：OrderStatus）；DDL 注释中的 delivered 已废弃，Java 全项目无该状态常量。
     * 非法值处理：管理端接口抛 400；数据库可存任意字符串，直连改库写非法值会使后续 CAS 全部落空、
     * 订单永久卡死；下单时由 Service 强制置 pending，客户端不可指定。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 交接码：用户送宠时向看护者出示的 4 位数字验证码，用于 confirmed → received。
     * 约束：LOGICAL（DB varchar(4) 可空、无 CHECK）；由服务端随机生成（4 位字符串，保留前导 0），
     * 客户端不应指定；数据库可存任意字符串，校验依赖 Service 比对。
     */
    @TableField(value = "handover_code_wsh")
    @Schema(description = "交接码")
    private String handover_code_wsh;

    /**
     * 接走码：独立 4 位数字验证码，与 handover_code_wsh 不同，用于首次合法接走确认。
     * 约束：LOGICAL（DB varchar(4) 可空、无 CHECK）；由服务端随机生成且保证与交接码不同
     * （来源：OrderServiceImpl）；客户端不应指定，数据库可存任意字符串。
     */
    @TableField(value = "pickup_code_wsh")
    @Schema(description = "独立接走码（4 位数字，字符串保留前导 0，与送达码不同）")
    private String pickup_code_wsh;

    /**
     * 接走确认时间 T：首次合法接走的服务器端时间，冻结后不再修改，是晚接计费的时间基准。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；由服务端在接走确认时写入，客户端不可指定；
     * 数据库可存任意时间值，冻结语义依赖 Service 实现。
     */
    @TableField(value = "checkout_confirmed_at_wsh")
    @Schema(description = "首次合法接走确认的服务端时间 T，冻结后不再修改")
    private LocalDateTime checkout_confirmed_at_wsh;

    /**
     * 实际晚接小时数 H：按服务端时间 T 与接宠时间计算，非预订夜数、非预约估算。
     * 约束：HARD（DB int NOT NULL DEFAULT '0'，无 CHECK）；由服务端计算写入，客户端不可指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "overtime_hours_wsh")
    @Schema(description = "实际晚接小时数 H（非预订夜数、非预约估算）")
    private Integer overtime_hours_wsh;

    /**
     * 晚接补费金额：按 H 与服务单价计算后冻结的金额。
     * 约束：HARD（DB decimal(10,2) NOT NULL DEFAULT '0.00'，无 CHECK）；由服务端计算并冻结写入，
     * 客户端不可指定；NULL 触发 1048/1364。
     */
    @TableField(value = "overtime_amount_wsh")
    @Schema(description = "冻结的晚接补费金额")
    private BigDecimal overtime_amount_wsh;

    /**
     * 晚接补费支付记录ID：唯一一笔补费支付；0 费时为 null。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端在补费支付成功后回填，客户端不可指定。
     */
    @TableField(value = "overtime_payment_id_wsh")
    @Schema(description = "唯一一笔晚接补费支付记录 ID；0 费时为 NULL")
    private Long overtime_payment_id_wsh;

    /**
     * 配送地址：用户送宠上门时的地址文本。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；由客户端下单请求提交并经 Service 覆盖写入，
     * 超长 1406。
     */
    @TableField(value = "delivery_address_wsh")
    @Schema(description = "配送地址")
    private String delivery_address_wsh;

    /**
     * 配送纬度：送宠地址的纬度，用于距离与位置留痕。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端可提交，原样入库，未发现值域校验。
     */
    @TableField(value = "delivery_latitude_wsh")
    @Schema(description = "配送纬度")
    private BigDecimal delivery_latitude_wsh;

    /**
     * 配送经度：送宠地址的经度，用于距离与位置留痕。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端可提交，原样入库，未发现值域校验。
     */
    @TableField(value = "delivery_longitude_wsh")
    @Schema(description = "配送经度")
    private BigDecimal delivery_longitude_wsh;

    /**
     * 配送位置来源：客户端上报的定位来源标识。
     * 约束：SOFT（DB varchar(50) 可空、无 CHECK）；客户端可提交并原样入库，
     * 具体取值以业务代码为准，待确认（UNKNOWN）。
     */
    @TableField(value = "delivery_location_source_wsh")
    @Schema(description = "配送位置来源")
    private String delivery_location_source_wsh;

    /**
     * 配送时间：预约的送宠时间。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；客户端可提交，原样入库；时间合法性依赖 Service 判断。
     */
    @TableField(value = "delivery_time_wsh")
    @Schema(description = "配送时间")
    private LocalDateTime delivery_time_wsh;

    /**
     * 接宠人空闲开始时间：配送时间窗口起点，用于约定交接时段。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；客户端可提交，原样入库。
     */
    @TableField(value = "receiver_available_start_wsh")
    @Schema(description = "接宠人空闲开始时间")
    private LocalDateTime receiver_available_start_wsh;

    /**
     * 接宠人空闲结束时间：配送时间窗口终点，用于约定交接时段。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；客户端可提交，原样入库。
     */
    @TableField(value = "receiver_available_end_wsh")
    @Schema(description = "接宠人空闲结束时间")
    private LocalDateTime receiver_available_end_wsh;

    /**
     * 紧急联系人姓名：服务期间的应急联络人。
     * 约束：FREE（DB varchar(50) 可空、无 CHECK）；客户端可提交，原样入库，超长 1406。
     */
    @TableField(value = "emergency_contact_name_wsh")
    @Schema(description = "紧急联系人姓名")
    private String emergency_contact_name_wsh;

    /**
     * 紧急联系人电话：服务期间的应急联系电话，数据库只存字符串。
     * 约束：FREE（DB varchar(20) 可空、无 CHECK）；客户端可提交，原样入库，超长 1406。
     */
    @TableField(value = "emergency_contact_phone_wsh")
    @Schema(description = "紧急联系人电话")
    private String emergency_contact_phone_wsh;

    /**
     * 接宠地址：服务结束后接回宠物的地址文本。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；客户端可提交，原样入库，超长 1406。
     */
    @TableField(value = "pickup_address_wsh")
    @Schema(description = "接宠地址")
    private String pickup_address_wsh;

    /**
     * 接宠纬度：接宠地址的纬度快照。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端可提交，原样入库。
     */
    @TableField(value = "pickup_latitude_wsh")
    @Schema(description = "接宠纬度")
    private BigDecimal pickup_latitude_wsh;

    /**
     * 接宠经度：接宠地址的经度快照。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端可提交，原样入库。
     */
    @TableField(value = "pickup_longitude_wsh")
    @Schema(description = "接宠经度")
    private BigDecimal pickup_longitude_wsh;

    /**
     * 接宠位置来源：客户端上报的定位来源标识。
     * 约束：SOFT（DB varchar(50) 可空、无 CHECK）；客户端可提交并原样入库，
     * 具体取值以业务代码为准，待确认（UNKNOWN）。
     */
    @TableField(value = "pickup_location_source_wsh")
    @Schema(description = "接宠位置来源")
    private String pickup_location_source_wsh;

    /**
     * 接宠时间：预约的接回宠物时间。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；客户端可提交，原样入库；时间合法性依赖 Service 判断。
     */
    @TableField(value = "pickup_time_wsh")
    @Schema(description = "接宠时间")
    private LocalDateTime pickup_time_wsh;

    /**
     * 送达时间：宠物主人标记送达（送宠完成）的时间。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；由服务端在送达操作时写入，客户端不可直接指定；
     * 注意 delivered 已非订单状态值，本字段只是历史时间戳留痕，非状态字段。
     */
    @TableField(value = "delivered_at_wsh")
    @Schema(description = "送达时间")
    private LocalDateTime delivered_at_wsh;

    /**
     * 送达地址：主人送达时的地址快照。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；由客户端上报后原样入库，超长 1406。
     */
    @TableField(value = "delivered_address_wsh")
    @Schema(description = "送达地址")
    private String delivered_address_wsh;

    /**
     * 送达纬度：主人送达时的定位快照。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端上报后原样入库。
     */
    @TableField(value = "delivered_latitude_wsh")
    @Schema(description = "送达纬度")
    private BigDecimal delivered_latitude_wsh;

    /**
     * 送达经度：主人送达时的定位快照。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端上报后原样入库。
     */
    @TableField(value = "delivered_longitude_wsh")
    @Schema(description = "送达经度")
    private BigDecimal delivered_longitude_wsh;

    /**
     * 送达定位精度：送达点定位精度（米）。
     * 约束：SOFT（DB decimal(10,2) 可空、无 CHECK）；客户端上报后原样入库。
     */
    @TableField(value = "delivered_accuracy_wsh")
    @Schema(description = "送达定位精度")
    private BigDecimal delivered_accuracy_wsh;

    /**
     * 接收时间：看护者/商家确认接宠的时间。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；由服务端在接宠确认时写入，客户端不可直接指定。
     */
    @TableField(value = "received_at_wsh")
    @Schema(description = "接宠时间")
    private LocalDateTime received_at_wsh;

    /**
     * 接收地址：看护者接宠时的地址快照。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；服务端按上报写入，超长 1406。
     */
    @TableField(value = "received_address_wsh")
    @Schema(description = "接收地址")
    private String received_address_wsh;

    /**
     * 接收纬度：看护者接宠时的定位快照。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端上报后原样入库。
     */
    @TableField(value = "received_latitude_wsh")
    @Schema(description = "接收纬度")
    private BigDecimal received_latitude_wsh;

    /**
     * 接收经度：看护者接宠时的定位快照。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；客户端上报后原样入库。
     */
    @TableField(value = "received_longitude_wsh")
    @Schema(description = "接收经度")
    private BigDecimal received_longitude_wsh;

    /**
     * 接收定位精度：接宠点定位精度（米）。
     * 约束：SOFT（DB decimal(10,2) 可空、无 CHECK）；客户端上报后原样入库。
     */
    @TableField(value = "received_accuracy_wsh")
    @Schema(description = "接收定位精度")
    private BigDecimal received_accuracy_wsh;

    /**
     * 接收距离：看护者到交接点的距离（米），用于围栏校验留痕。
     * 约束：SOFT（DB decimal(10,1) 可空、无 CHECK）；由服务端计算写入，客户端不可指定。
     */
    @TableField(value = "received_distance_m_wsh")
    @Schema(description = "接收距离")
    private BigDecimal received_distance_m_wsh;

    /**
     * 服务开始时间：看护者开始护理服务的时间。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；由服务端在开始服务时写入，客户端不可直接指定。
     */
    @TableField(value = "started_at_wsh")
    @Schema(description = "服务开始时间")
    private LocalDateTime started_at_wsh;

    /**
     * 开始服务照片：服务开始时拍摄的宠物照片 URL。
     * 约束：SOFT（DB varchar(1000) 可空、无 CHECK）；客户端上报 URL 后原样入库，超长 1406。
     */
    @TableField(value = "start_photo_wsh")
    @Schema(description = "开始服务照片")
    private String start_photo_wsh;

    /**
     * 服务完成时间：订单结算前记录的服务完成时间。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；由服务端在完成服务时写入，客户端不可直接指定。
     */
    @TableField(value = "completed_at_wsh")
    @Schema(description = "服务完成时间")
    private LocalDateTime completed_at_wsh;

    /**
     * 最终报告是否已生成：0-未生成 1-已生成。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '0'，无 CHECK）；由 AI 报告流程服务端置 1，
     * 客户端不应指定；数据库可存任意整数，业务判断依赖 Service 对 1 的判断。
     */
    @TableField(value = "final_report_generated_wsh")
    @Schema(description = "最终报告是否已生成")
    private Integer final_report_generated_wsh;    // 0:未生成 1:已生成

    /**
     * 订单备注：用户或商家填写的自由文本。
     * 约束：FREE（DB text，无 CHECK）；客户端可提交并原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "remark_wsh")
    @Schema(description = "备注")
    private String remark_wsh;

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
     * 创建时间：订单创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：订单最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
