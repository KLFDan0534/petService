package com.pet.fulfillment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

/**
 * 护理打卡每日状态汇总数据；由服务端按应打卡日期与已上传打卡记录计算得出。
 */
@Getter
@Setter
public class DailyStatusDTO {
    /**
     * 用途：应打卡日期列表
     * 输入来源：护理打卡状态计算
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "应打卡日期列表")
    private List<String> required_days_wsh;
    /**
     * 用途：已打卡日期列表
     * 输入来源：护理打卡状态计算
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "已打卡日期列表")
    private List<String> uploaded_days_wsh;
    /**
     * 用途：缺卡日期列表
     * 输入来源：护理打卡状态计算
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "缺卡日期列表")
    private List<String> missing_days_wsh;
    /**
     * 用途：是否已完成
     * 输入来源：护理打卡状态计算
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "是否已完成")
    private boolean complete_wsh;
    /**
     * 用途：打卡记录数
     * 输入来源：护理打卡状态计算
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "打卡记录数")
    private int record_count_wsh;
}
