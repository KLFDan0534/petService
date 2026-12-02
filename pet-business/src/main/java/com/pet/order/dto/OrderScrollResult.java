package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 订单游标分页结果（面向订单列表页 Orders.vue / MerchantOrders.vue / KeeperWorkflow.vue 的下拉加载）。
 *
 * <p>展示用途：只回答“这一页有哪些订单、下一页从哪里开始”。不用 PageResult 是因为游标分页无页码概念、
 * 也无需每次 COUNT 全量（大表额外成本）。由服务端组装（{@code OrderServiceImpl}，
 * pet-business/.../order/service/impl/OrderServiceImpl.java:3112-3120），为只读响应对象，客户端传值不生效。
 *
 * <p>游标内容为 {@code base64(created_at ISO-8601 + "|" + id)}，由服务端生成，前端只需原样回传、不要解析。
 */
@Data
public class OrderScrollResult {
    /**
     * 展示含义：当前页订单列表，前端逐条渲染订单卡片。
     * 数据来源：{@code toDTOEnrichedList(pageRows)}（OrderServiceImpl.java:3113）；空实例 {@code empty()} 用 {@code List.of()}（:43）。
     * 计算/格式化：是，DTO 富化投影。null 可能性：非 null，可为空列表；前端 Orders.vue:416 / KeeperWorkflow.vue:800 遍历。
     */
    @Schema(description = "当前页订单列表")
    private List<OrderDTO> list_wsh;
    /**
     * 展示含义：下一页游标；为 null 表示已到末尾。
     * 数据来源：{@code encodeCursor(last.created_at, last.id)}（:3118）；空实例设 null（:44）。
     * 计算/格式化：是，base64 编码游标，前端原样回传不解析。
     * null 可能性：null = 已到末尾（VO:26）；前端 Orders.vue:416 以 {@code || ''} 兜底、MerchantOrders.vue:279 用空串终止。
     */
    @Schema(description = "下一页游标；为 null 表示已到末尾")
    private String next_cursor_wsh;
    /**
     * 展示含义：是否还有下一页，供前端决定是否继续加载。
     * 数据来源：{@code rows.size() > pageSize}（:3109,3114）。
     * 计算/格式化：是，服务端判定。null 可能性：非 null；前端 {@code Boolean(payload.has_more_wsh)}（MerchantOrders.vue:280）。
     */
    @Schema(description = "是否还有下一页")
    private Boolean has_more_wsh;
    /**
     * 展示含义：本页实际返回条数。
     * 数据来源：{@code pageRows.size()}（:3115）；空实例设 0（:46）。
     * 计算/格式化：是，计数。null 可能性：非 null（0..pageSize）；前端未消费。
     */
    @Schema(description = "本页返回条数")
    private Integer size_wsh;

    /**
     * 业务作用：构造「已到末尾」的空结果。
     * 业务规则：list 为空集合而非 null，前端可直接遍历。
     *
     * @return 空结果
     */
    public static OrderScrollResult empty() {
        OrderScrollResult result = new OrderScrollResult();
        result.setList_wsh(List.of());
        result.setNext_cursor_wsh(null);
        result.setHas_more_wsh(false);
        result.setSize_wsh(0);
        return result;
    }
}
