package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ComplaintCreateRequestDTO {
    @NotNull(message = "请选择本人订单")
    private Long order_id_wsh;

    @Schema(description = "本次服务 service 或订单寄养员 keeper")
    @NotBlank(message = "请选择投诉对象")
    private String target_type_wsh;

    @Schema(description = "投诉寄养员时传入订单当前的寄养员编号")
    private Long target_id_wsh;

    @NotBlank(message = "请填写投诉说明")
    @Size(max = 2000, message = "投诉说明不能超过2000字")
    private String content_wsh;

    @Schema(description = "本人上传到 complaints 的照片地址，逗号分隔")
    @NotBlank(message = "请上传照片证据")
    private String images_wsh;
}
