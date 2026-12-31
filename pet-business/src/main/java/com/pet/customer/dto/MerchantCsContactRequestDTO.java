package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 联系商家客服请求。
 */
@Data
public class MerchantCsContactRequestDTO {
    @Schema(description = "要咨询的商家ID")
    @NotNull(message = "请先选择要咨询的商家")
    private Long merchant_id_wsh;
}
