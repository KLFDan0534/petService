package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 订单快照响应数据；由 order_snapshot 表的 JSON 字段还原，记录下单时刻各业务对象的冻结形态。
 */
@Data
public class OrderSnapshotDTO {
    /**
     * 用途：快照ID
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "快照ID")
    private Long id_wsh;
    /**
     * 用途：订单ID
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：订单号
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单号")
    private String order_no_wsh;
    /**
     * 用途：主人快照
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "主人快照")
    private Map<String, Object> owner_snapshot_wsh;
    /**
     * 用途：宠物快照
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "宠物快照")
    private Map<String, Object> pet_snapshot_wsh;
    /**
     * 用途：商家快照
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "商家快照")
    private Map<String, Object> merchant_snapshot_wsh;
    /**
     * 用途：托管人快照
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "托管人快照")
    private Map<String, Object> keeper_snapshot_wsh;
    /**
     * 用途：服务快照
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "服务快照")
    private Map<String, Object> service_snapshot_wsh;
    /**
     * 用途：地址快照
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "地址快照")
    private Map<String, Object> address_snapshot_wsh;
    /**
     * 用途：价格快照
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "价格快照")
    private Map<String, Object> price_snapshot_wsh;
    /**
     * 用途：创建时间
     * 输入来源：order_snapshot 表 JSON 字段还原
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
