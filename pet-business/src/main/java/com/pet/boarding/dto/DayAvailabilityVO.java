package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

/**
 * 单日可预约性视图对象。
 *
 * <p>展示用途：面向用户端「创建订单」弹窗（CreateOrderDialog），按天告知某服务当日能否预约，
 * 由服务端组装的只读响应（{@code ServiceAvailabilityServiceImpl#buildDay}，
 * pet-business/.../boarding/service/impl/ServiceAvailabilityServiceImpl.java:300-305），客户端传值不生效。
 *
 * <p>{@code reason_code_wsh} 在不可预约时说明原因，可取值：
 * <ul>
 *   <li>{@code MERCHANT_REST_DAY}：商家休息日</li>
 *   <li>{@code KEEPER_ON_LEAVE}：看护员当天请假</li>
 *   <li>{@code CAPACITY_EXCEEDED}：看护员当天容量已满</li>
 * </ul>
 * <p>以上原因码为英文枚举串，前端 statusMaps.js 无对应中文映射（前端仅判空，未翻译文案）。
 */
@Getter
@Setter
public class DayAvailabilityVO {

    /**
     * 展示含义：所查询的目标日期，前端按此日期分组展示当天可预约性。
     * 数据来源：{@code buildDay}（:301），由循环 from→effectiveTo（:142）生成，范围今天起、≤ 预约窗口天数。
     * 计算/格式化：否，服务端日期原值。
     * null 可能性：非 null；前端 CreateOrderDialog.vue 按日期展示。
     */
    private LocalDate date_wsh;

    /**
     * 展示含义：当天是否可以预约下单（true 可约 / false 不可约）。
     * 数据来源：{@code !windows.isEmpty()}（:283），请假（:289）、满容（:295）时置 false（:302）。
     * 计算/格式化：是，服务端判定后下发布尔值；前端 CreateOrderDialog.vue:366 据此过滤可约日期。
     * null 可能性：非 null。
     */
    private Boolean bookable_wsh;

    /**
     * 展示含义：不可预约时的原因码；可预约时为 null。
     * 数据来源：{@code buildDay} 按休息日（:284）、请假（:290）、满容（:296）确定性生成，优先级见 :273。
     * 计算/格式化：是，服务端生成英文原因码。
     * null 可能性：可预约时为 null；前端测试 CreateOrderDialog2.spec.js:179 显式构造 null 分支，
     * 页面未映射中文文案（statusMaps.js 无此类映射）。
     * 状态映射：原始值 MERCHANT_REST_DAY / KEEPER_ON_LEAVE / CAPACITY_EXCEEDED，前端无中文文案映射。
     */
    private String reason_code_wsh;

    /**
     * 展示含义：当天的营业窗口列表，供用户选择具体时段；不可预约时为空列表。
     * 数据来源：{@code bookable ? windowVOs : List.of()}（:304）。
     * 计算/格式化：否，服务端组装列表。
     * null 可能性：非 null，但不可约时为空列表（非 null）；前端遍历前先判 bookable。
     */
    private List<AvailabilityWindowVO> windows_wsh;
}
