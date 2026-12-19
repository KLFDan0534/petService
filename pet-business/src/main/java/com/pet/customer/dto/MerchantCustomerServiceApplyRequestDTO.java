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
    /** 合法值：@NotNull + 已通过审核且非本人商家；注解：非 null。；非法处理：缺 → 400；非法 → 404/400（:66-78）（拒绝）。 */
    @Schema(description = "商家ID")
    @NotNull(message = "商家ID不能为空")
    private Long merchant_id_wsh;

    /** 合法值：trimToNull。；非法处理：空串 → null（:102）。 */
    @Schema(description = "申请备注")
    private String applicant_note_wsh;
}
