package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 部分更新寄养服务请求，仅非 null 字段覆盖；图册非 null 时整体替换。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class ServiceItemUpdateRequestDTO {

    /**
     * 用途：服务名称。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：@Size(max=100)（端点无 @Valid，注解失效）+ Service validateName。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：空/超长 → Service 400（:775-782）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "服务名称")
    @Size(max = 100, message = "服务名称不能超过100个字符")
    private String name_wsh;

    /**
     * 用途：分类ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "分类ID")
    private Long category_id_wsh;

    /**
     * 用途：服务描述。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：≤2000，Service 校验；注解：长度约束 (max = 2000, message = "服务描述不能超过2000个字符")。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：超长 → 400（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "服务描述")
    @Size(max = 2000, message = "服务描述不能超过2000个字符")
    private String description_wsh;

    /**
     * 用途：价格。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：非 null 时按 validatePrice。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：非法 → 400（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "价格")
    private BigDecimal price_wsh;

    /**
     * 用途：单位（night/session/hour；未传则保留原单位）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：BookingUnit 归一；注解：长度约束 (max = 20, message = "计费单位不能超过20个字符")。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：未知 → 400（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "单位（night/session/hour；未传则保留原单位）")
    @Size(max = 20, message = "计费单位不能超过20个字符")
    private String unit_wsh;

    /**
     * 用途：单次服务时长（分钟），未传则按单位默认值：night=1440；session=60；hour=60。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "单次服务时长（分钟），未传则按单位默认值：night=1440；session=60；hour=60")
    private Integer duration_minutes_wsh;

    /**
     * 用途：图片(逗号分隔，历史兼容字段)。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "图片(逗号分隔，历史兼容字段)")
    private String images_wsh;

    /**
     * 用途：状态码（白名单校验）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：SERVICE_ENABLED/SERVICE_DISABLED。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：非法 → 400（:808-813）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 用途：非 null 整体替换；空集合清空。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：同 create 规则。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）
     * 非法处理：非法 → 400/403（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:217-269（仅非 null 覆盖）。
     */
    @Schema(description = "图册（非 null 时整体替换：文件ID + 排序 + 封面；空集合表示清空）")
    private List<ServiceMediaItemDTO> media_wsh;
}
