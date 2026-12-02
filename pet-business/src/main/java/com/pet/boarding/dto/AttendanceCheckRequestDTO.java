package com.pet.boarding.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 看护者到店/离店考勤打卡请求，由服务端做经纬度范围与地理围栏校验。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class AttendanceCheckRequestDTO {
    /**
     * 用途：签到/签退纬度（地理围栏校验）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull + 有效经纬度；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）
     * 非法处理：缺 → @Valid 400；坐标无效 → Service 400（:355）（拒绝）。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）。
     */
    @Schema(description = "纬度")
    @NotNull(message = "纬度不能为空")
    private BigDecimal latitude_wsh;

    /**
     * 用途：签到/签退经度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull + 有效经纬度；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）
     * 非法处理：缺 → @Valid 400；坐标无效 → Service 400（:355）（拒绝）。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）。
     */
    @Schema(description = "经度")
    @NotNull(message = "经度不能为空")
    private BigDecimal longitude_wsh;

    /**
     * 用途：地址（trimToNull 后存）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：trim 后非空。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）
     * 非法处理：空串 → null（:399）。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）。
     */
    @Schema(description = "地址")
    private String address_wsh;

    /**
     * 用途：定位精度（setScale 2）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：BigDecimal，保留 2 位。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）
     * 非法处理：scale 截断（:389）。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）。
     */
    @Schema(description = "定位精度")
    private BigDecimal accuracy_wsh;

    /**
     * 用途：定位来源（DTO 有字段，Service 未读写）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）
     * 非法处理：未被 Service 读取，不落库（IGNORED）。
     * 来源：pb:boarding/service/impl/KeeperAttendanceServiceImpl.java:92-96,121-125,351-369（坐标范围/围栏校验）。
     */
    @Schema(description = "定位来源")
    private String location_source_wsh;
}
