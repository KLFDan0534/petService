package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 申请成为商家客服的入驻请求。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class MerchantCustomerServiceApplyRequestDTO {
    /**
     * 用途：商家ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull + 已通过审核且非本人商家；注解：非 null。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:66-103
     * 非法处理：缺 → 400；非法 → 404/400（:66-78）（拒绝）。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:66-103。
     */
    @Schema(description = "商家ID")
    @NotNull(message = "商家ID不能为空")
    private Long merchant_id_wsh;

    /**
     * 用途：申请备注。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：trimToNull。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:66-103
     * 非法处理：空串 → null（:102）。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:66-103。
     */
    @Schema(description = "申请备注")
    private String applicant_note_wsh;
}
