package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 服务列表分页查询结果（面向管理端服务管理列表，如 Dashboard / MerchantServices）。
 * <p>
 * 展示用途：一页服务列表 + 总数 + 回显的页码/页大小，供前端分页控件渲染。
 * 由服务端组装的只读响应，字段通过全参构造器注入
 * （{@code ServiceItemServiceImpl}，pet-business/.../boarding/service/impl/ServiceItemServiceImpl.java:427,444,492），
 * 客户端传值不生效；字段非 UNKNOWN（03 报告 §2.3 已排除：由 {@code @AllArgsConstructor} 构造赋值）。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ServiceQueryResultVO {
    /**
     * 展示含义：当前页服务列表，前端逐条渲染服务卡片。
     * 数据来源：{@code dtos.subList}（:490-492）；空结果 {@code new ArrayList<>()}（:427,444）。
     * 计算/格式化：是，分页切片。
     * null 可能性：非 null，可为空列表；前端 Dashboard 等消费 items_wsh。
     */
    @Schema(description = "当前页服务列表")
    private List<ServiceItemDTO> items_wsh;

    /**
     * 展示含义：满足筛选条件的服务总数，用于分页控件计算总页数。
     * 数据来源：{@code int total = dtos.size()}（:488）→ 构造器（:492）。
     * 计算/格式化：是，服务端计数。null 可能性：非 null（基本类型 long）。
     */
    @Schema(description = "满足条件的服务总数")
    private long total_wsh;

    /**
     * 展示含义：当前页码（回显前端请求值）。数据来源：入参 page 直接回传（:492）。
     * 计算/格式化：否。null 可能性：非 null（≥1）。
     */
    @Schema(description = "当前页码")
    private int page_wsh;

    /**
     * 展示含义：每页大小（回显前端请求值）。数据来源：入参 size 直接回传（:492）。
     * 计算/格式化：否。null 可能性：非 null（>0）。
     */
    @Schema(description = "每页大小")
    private int size_wsh;
}
