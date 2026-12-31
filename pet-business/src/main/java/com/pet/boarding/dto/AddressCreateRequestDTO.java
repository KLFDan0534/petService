package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "预约联系人")
public class AddressCreateRequestDTO {
    public static final String PHONE_PATTERN = "(?=(?:[^0-9]*[0-9]){6})[0-9+() -]{6,20}";

    @Schema(description = "联系人")
    @NotBlank(message = "联系人不能为空")
    @Size(max = 50, message = "联系人不能超过50个字符")
    private String name_wsh;

    @Schema(description = "联系电话")
    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = PHONE_PATTERN, message = "联系电话须含至少6位数字，最多20个字符")
    private String phone_wsh;
}
