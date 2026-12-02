package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 新建寄养服务请求，含计费单位、时长、价格与图册条目的服务端二次校验。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class ServiceItemCreateRequestDTO {

    /**
     * 用途：服务名称。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank @Size(max=100)；Service 同规则复校；注解：非空（trim 后非空白）；长度约束 (max = 100, message = "服务名称不能超过100个字符")。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：空/超长 → @Valid 400；Service 400（:775-782）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "服务名称")
    @NotBlank(message = "服务名称不能为空")
    @Size(max = 100, message = "服务名称不能超过100个字符")
    private String name_wsh;

    /**
     * 用途：服务分类ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull + 启用的分类；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：缺 → 400；不存在/禁用 → 400（:816）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "服务分类ID")
    @NotNull(message = "服务分类不能为空")
    private Long category_id_wsh;

    /**
     * 用途：服务描述。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：@Size(max=2000)；注解：长度约束 (max = 2000, message = "服务描述不能超过2000个字符")。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：超长 → 400（E1）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "服务描述")
    @Size(max = 2000, message = "服务描述不能超过2000个字符")
    private String description_wsh;

    /**
     * 用途：价格。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull @DecimalMin(0) @DecimalMax(1000000)；Service 另限 2 位小数；注解：非 null；≥ (value = "0.00", message = "价格不能为负数")；≤ (value = "1000000.00", message = "价格不能超过上限")。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：非法 → 400（:792-805）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "价格")
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.00", message = "价格不能为负数")
    @DecimalMax(value = "1000000.00", message = "价格不能超过上限")
    private BigDecimal price_wsh;

    /**
     * 用途：night/session/hour（BookingUnit.normalize 归一）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：BookingUnit 支持值；注解：长度约束 (max = 20, message = "计费单位不能超过20个字符")。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：未知值 → BusinessException 400（:876-880）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "单位（night/session/hour；夜/晚、次/课时、小时 自动归一）")
    @Size(max = 20, message = "计费单位不能超过20个字符")
    private String unit_wsh;

    /**
     * 用途：时长，按单位规则计算/默认。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：night=1440；hour 60 倍数 15..1440。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：非法 → 400（BookingUnit.resolveDurationMinutes）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "单次服务时长（分钟），必填：night=1440；session 默认60；hour 须为60的整数倍，范围15..1440")
    private Integer duration_minutes_wsh;

    /**
     * 用途：历史兼容逗号分隔图片。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "图片(逗号分隔，历史兼容字段)")
    private String images_wsh;

    /**
     * 用途：图册条目（file_id + 排序 + 封面）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：文件记录存在/用途 product/归属本商家；排序连续唯一；恰好一个封面。
     * 约束：归属/范围：见合法值。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）
     * 非法处理：非法 → 400/403（ServiceMediaServiceImpl.java:108-183）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:186-199,775-805,871-885（二次校验+单位归一）。
     */
    @Schema(description = "图册（文件ID + 排序 + 封面；服务端校验归属与用途）")
    private List<ServiceMediaItemDTO> media_wsh;
}
