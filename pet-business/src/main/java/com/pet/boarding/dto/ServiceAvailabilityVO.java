package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 服务动态可预约性视图对象。
 *
 * <p>展示用途：面向用户端「创建订单」弹窗（CreateOrderDialog），一次性返回某服务的计费规则、
 * 预约窗口与按天拆分的可预约性，供前端渲染下单选项。由服务端组装的只读响应对象
 * （{@code ServiceAvailabilityServiceImpl#getAvailability}，
 * pet-business/.../boarding/service/impl/ServiceAvailabilityServiceImpl.java:146-168），客户端传值不生效。
 *
 * <p>{@code schedule_source_wsh}：营业窗口来源，{@code business_hours}（营业时间配置）或
 * {@code legacy_unrestricted}（无配置时的兼容兜底）。{@code days_wsh}：按天拆分的可预约性，含窗口与槽位列表。
 *
 * <p>说明：下列多个计费规则字段（timezone/slot_minutes/schedule_source/generated_at/
 * checkin_anchor_time/checkout_grace_minutes/early_limit_minutes/hourly_price/overtime_price_mode、
 * service_version/price）前端 src 全无消费，仅契约保留，详见各字段注释。
 */
@Getter
@Setter
public class ServiceAvailabilityVO {

    /** 展示含义：服务 ID，前端据此定位具体服务。数据来源：{@code service.getId_wsh()}（:147）。计算/格式化：否。null：非 null（DB 主键）。 */
    private Long service_id_wsh;

    /** 展示含义：服务所属商家 ID。数据来源：{@code merchant.getId_wsh()}（:148）。计算/格式化：否。null：非 null。 */
    private Long merchant_id_wsh;

    /**
     * 展示含义：服务版本串（由服务更新时间格式化生成），用于下单快照一致性校验。
     * 数据来源：{@code formatVersion(service.getUpdated_at_wsh())}（:149）。
     * 计算/格式化：是，服务端格式化 updated_at。
     * null 可能性：updated_at 为 null 时可为 null；注意本接口该字段前端未消费，
     * 前端下单实际取的是详情接口 {@code ServiceProductDetailVO.service_version_wsh}（CreateOrderDialog.vue:657）。
     */
    private String service_version_wsh;

    /**
     * 展示含义：规范化后的计费单位，决定后续计价与预约模式。
     * 数据来源：{@code normalizeServiceUnit(service)}（:135,150）。
     * 计算/格式化：是，服务端规范化。
     * null 可能性：非 null；状态映射：原始值 night / session / hour（非中文码，前端 CreateOrderDialog 据此分支）。
     */
    private String unit_wsh;

    /**
     * 展示含义：预约模式，决定前端按连续区间还是按时间段槽位选择。
     * 数据来源：{@code BookingUnit.bookingMode(unit)}（:151）。
     * 计算/格式化：是，服务端派生。
     * null 可能性：非 null；状态映射：interval / slot，前端 CreateOrderDialog.vue:660,1032 消费。
     */
    private String booking_mode_wsh;

    /** 展示含义：单次服务时长（分钟）。数据来源：{@code BookingUnit.resolveDurationMinutes}（:136,152）。计算/格式化：是，服务端规范化。null：非 null（>0）。 */
    private Integer duration_minutes_wsh;

    /**
     * 展示含义：服务单价（服务端权威价格）。
     * 数据来源：{@code service.getPrice_wsh()}（:153）。
     * 计算/格式化：否，实体价格原值。
     * null 可能性：可为 null（历史服务未定价）；前端下单价格另取详情接口 r.data.price_wsh（:658），本字段前端未消费。
     */
    private java.math.BigDecimal price_wsh;

    /** 展示含义：时区固定值。数据来源：{@code BusinessHoursTargetResolver.ZONE.getId()}（:154）。计算/格式化：否。null：非 null（固定 Asia/Shanghai）；前端未消费。 */
    private String timezone_wsh;

    /** 展示含义：槽位粒度（分钟，如 30/60）。数据来源：配置字段（:155,401-404）。计算/格式化：否。null：非 null（有配置默认）；前端未消费。 */
    private Integer slot_minutes_wsh;

    /**
     * 展示含义：可预约窗口天数（含首尾），前端日期选择范围的上限。
     * 数据来源：配置 {@code booking.max-booking-days}（:158），默认 91（今天起 90 天）。
     * 计算/格式化：否，配置读取。
     * null 可能性：非 null；前端 CreateOrderDialog.vue:767,1123 以此为权威。
     */
    private Integer booking_window_days_wsh;

    /**
     * 展示含义：营业窗口来源标识。
     * 数据来源：{@code hours==null||empty ? "legacy_unrestricted" : "business_hours"}（:131-132,156）。
     * 计算/格式化：是，服务端判定。
     * null 可能性：非 null；状态映射：business_hours / legacy_unrestricted，前端未消费。
     */
    private String schedule_source_wsh;

    /** 展示含义：本查询结果的服务端生成时间。数据来源：{@code LocalDateTime.now(ZONE)}（:157）。计算/格式化：是。null：非 null；前端未消费。 */
    private LocalDateTime generated_at_wsh;

    /** 展示含义：按天拆分的可预约性列表，前端据此渲染日历。数据来源：{@code buildDay} 循环（:142-144）→ :159。计算/格式化：是。null：非 null（可空列表）；前端 CreateOrderDialog.vue:413 等消费。 */
    private List<DayAvailabilityVO> days_wsh;

    // 按夜计价规则描述（仅 night 返回）

    /**
     * 展示含义：入住锚点时刻（night 单位固定 14:00）。
     * 数据来源：{@code OrderPricing.CHECKIN_ANCHOR_TIME.toString()}（:162），仅 night 单位赋值。
     * 计算/格式化：否，常量透传。
     * null 可能性：非 night 单位时为 null；前端未消费。
     */
    private String checkin_anchor_time_wsh;

    /**
     * 展示含义：免费接走宽限分钟数（night 固定 30）。
     * 数据来源：{@code OrderPricing.CHECKOUT_GRACE_MINUTES}（:163），仅 night 赋值。
     * 计算/格式化：否，常量透传。
     * null 可能性：非 night 时为 null；前端未消费。
     */
    private Integer checkout_grace_minutes_wsh;

    /**
     * 展示含义：提前送达按小时计费的门槛分钟数（night 固定 180）。
     * 数据来源：{@code OrderPricing.EARLY_LIMIT_MINUTES}（:164），仅 night 赋值。
     * 计算/格式化：否，常量透传。
     * null 可能性：非 night 时为 null；前端未消费。
     */
    private Integer early_limit_minutes_wsh;

    /**
     * 展示含义：派生小时价 = 夜价 ÷ 24（仅供展示）。
     * 数据来源：{@code OrderPricing.nightHourlyPrice(service.getPrice_wsh())}（:165），仅 night 赋值。
     * 计算/格式化：是，服务端派生；注释明确禁止前端自行计算。
     * null 可能性：非 night 或 price 为 null 时为 null；前端未消费。
     */
    private java.math.BigDecimal hourly_price_wsh;

    /**
     * 展示含义：晚接费派生模式标识（night 固定 {@code night_div_24}）。
     * 数据来源：{@code OrderPricing.OVERTIME_PRICE_MODE}（:166），仅 night 赋值。
     * 计算/格式化：否，常量透传。
     * null 可能性：非 night 时为 null；前端未消费。
     */
    private String overtime_price_mode_wsh;
}
