package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
public class WithdrawalApplyRequestDTO {
    @Schema(description = "提现金额")
    private BigDecimal amount_wsh;
    private String payment_password_wsh;
}
