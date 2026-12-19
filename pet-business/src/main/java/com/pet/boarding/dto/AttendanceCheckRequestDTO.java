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
    /** 合法值：@NotNull + 有效经纬度；注解：非 null。；非法处理：缺 → @Valid 400；坐标无效 → Service 400（:355）（拒绝）。 */
    @Schema(description = "纬度")
    @NotNull(message = "纬度不能为空")
    private BigDecimal latitude_wsh;

    /** 合法值：@NotNull + 有效经纬度；注解：非 null。；非法处理：缺 → @Valid 400；坐标无效 → Service 400（:355）（拒绝）。 */
    @Schema(description = "经度")
    @NotNull(message = "经度不能为空")
    private BigDecimal longitude_wsh;

    /** 合法值：trim 后非空。；非法处理：空串 → null（:399）。 */
    @Schema(description = "地址")
    private String address_wsh;

    /** 合法值：BigDecimal，保留 2 位。；非法处理：scale 截断（:389）。 */
    @Schema(description = "定位精度")
    private BigDecimal accuracy_wsh;

    /** 合法值：无限制。；非法处理：未被 Service 读取，不落库（IGNORED）。 */
    @Schema(description = "定位来源")
    private String location_source_wsh;
}
