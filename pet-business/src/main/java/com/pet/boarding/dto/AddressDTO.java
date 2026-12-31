package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "预约联系方式")
public class AddressDTO {
    @Schema(description = "联系人ID")
    private Long id_wsh;
    @Schema(description = "联系人")
    private String name_wsh;
    @Schema(description = "联系电话")
    private String phone_wsh;
    @Schema(description = "是否为默认联系人")
    private Integer is_default_wsh;
}
