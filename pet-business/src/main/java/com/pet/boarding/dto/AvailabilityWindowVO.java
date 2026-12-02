package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 单个营业窗口视图对象（半开区间 [start_wsh, end_wsh)）。
 *
 * <p>展示用途：面向用户端「创建订单」弹窗（CreateOrderDialog），展示某服务在某一天可下单的营业窗口及窗口内可选起始时间点。
 * 由服务端组装的只读响应对象，字段均由服务端生成/派生（{@code ServiceAvailabilityServiceImpl#toWindowVOs}，
 * pet-business/.../boarding/service/impl/ServiceAvailabilityServiceImpl.java:388-392），客户端传值不生效。
 *
 * <p>窗口不跨天：跨午夜时段按天拆分（如周一 22:00-02:00 拆为周一 [22:00, 24:00) 与
 * 周二 [00:00, 02:00) 两个窗口）；{@code slots_wsh} 最后一个槽位保证不超过窗口结束边界。
 */
@Getter
@Setter
public class AvailabilityWindowVO {

    /**
     * 展示含义：该营业窗口的开始时刻（Asia/Shanghai 墙钟时间），前端展示为可选时段的起点。
     * 数据来源：{@code ServiceAvailabilityServiceImpl#toWindowVOs} 取 {@code w.start()}（:389），
     * 窗口来自 {@code resolver.windowsForDate}（:281）或无营业配置时的全天兜底窗口（:278-280）。
     * 计算/格式化：否，服务端时间原值下发。
     * null 可能性：非 null；前端 CreateOrderDialog.vue:366,372 随 bookable/windows 遍历渲染。
     */
    private LocalDateTime start_wsh;

    /**
     * 展示含义：该营业窗口的结束时刻（不包含，半开区间右端），前端据此判断时段边界。
     * 数据来源：{@code toWindowVOs} 取 {@code w.end()}（:390）；跨午夜时段已按天拆分。
     * 计算/格式化：否，服务端时间原值下发。
     * null 可能性：非 null；前端直接消费，无兜底。
     */
    private LocalDateTime end_wsh;

    /**
     * 展示含义：窗口内可供选择的起始时间点列表（ISO 本地日期时间串），用户从中挑选下单时间。
     * 数据来源：{@code generateSlots}（:374,407-430）按槽位粒度生成，并按看护人容量过滤（:375-383）；
     * 空槽位窗口被丢弃（:385-387）。
     * 计算/格式化：是，服务端生成 ISO 时间串后下发，前端不自行计算。
     * null 可能性：非 null 且为空列表时窗口不会出现；前端 CreateOrderDialog.vue:366,372 遍历渲染。
     */
    private List<String> slots_wsh;
}
