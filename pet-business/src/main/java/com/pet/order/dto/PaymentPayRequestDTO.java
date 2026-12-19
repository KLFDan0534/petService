package com.pet.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentPayRequestDTO {
    private String pay_no_wsh;

    @NotBlank(message = "请输入支付密码")
    @Pattern(regexp = "[0-9]{6}", message = "支付密码必须是 6 位数字")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String payment_password_wsh;

    public String getPay_no_wsh() {
        return pay_no_wsh == null ? null : pay_no_wsh.trim();
    }
}
