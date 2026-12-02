package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 看护者考勤记录响应，含服务端 Haversine 计算的签到/签退距离与在岗推导状态。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Getter
@Setter
public class KeeperAttendanceDTO {
    /**
     * 用途：考勤记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "考勤记录ID")
    private Long id_wsh;
    /**
     * 用途：看护者ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "看护者ID")
    private Long keeper_id_wsh;
    /**
     * 用途：商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：看护者名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "看护者名称")
    private String keeper_name_wsh;
    /**
     * 用途：商家名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "商家名称")
    private String merchant_name_wsh;
    /**
     * 用途：签到时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签到时间")
    private LocalDateTime check_in_at_wsh;
    /**
     * 用途：签到纬度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签到纬度")
    private BigDecimal check_in_latitude_wsh;
    /**
     * 用途：签到经度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签到经度")
    private BigDecimal check_in_longitude_wsh;
    /**
     * 用途：签到地址。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签到地址")
    private String check_in_address_wsh;
    /**
     * 用途：签到精度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签到精度")
    private BigDecimal check_in_accuracy_wsh;
    /**
     * 用途：签到距离（服务端 Haversine 计算）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签到距离(米)")
    private BigDecimal check_in_distance_wsh;
    /**
     * 用途：签退时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签退时间")
    private LocalDateTime check_out_at_wsh;
    /**
     * 用途：签退纬度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签退纬度")
    private BigDecimal check_out_latitude_wsh;
    /**
     * 用途：签退经度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签退经度")
    private BigDecimal check_out_longitude_wsh;
    /**
     * 用途：签退地址。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签退地址")
    private String check_out_address_wsh;
    /**
     * 用途：签退精度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签退精度")
    private BigDecimal check_out_accuracy_wsh;
    /**
     * 用途：签退距离(米)。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签退距离(米)")
    private BigDecimal check_out_distance_wsh;
    /**
     * 用途：签到半径(米)。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "签到半径(米)")
    private Integer radius_meters_wsh;
    /**
     * 用途：是否在线（check_out_at==null 推导）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "是否在岗")
    private Boolean on_duty_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：更新时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:439-459（含服务端计算 on_duty）。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
