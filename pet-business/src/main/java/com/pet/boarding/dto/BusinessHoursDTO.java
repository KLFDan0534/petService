package com.pet.boarding.dto;

import lombok.Data;
import java.time.LocalTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 营业时间数据传输对象
 * @author: wsh
 * @date: 2026/06/24 11:05
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class BusinessHoursDTO {
    /**
     * 用途：营业时间ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）。
     */
    @Schema(description = "营业时间ID")
    private Long id_wsh;
    /**
     * 用途：商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：星期几。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）。
     */
    @Schema(description = "星期几")
    private Integer day_of_week_wsh;
    /**
     * 用途：营业开始时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）。
     */
    @Schema(description = "营业开始时间")
    private LocalTime open_time_wsh;
    /**
     * 用途：营业结束时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）。
     */
    @Schema(description = "营业结束时间")
    private LocalTime close_time_wsh;
    /**
     * 用途：是否休息。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:90-95（entity → DTO）。
     */
    @Schema(description = "是否休息")
    private Integer is_closed_wsh;
}