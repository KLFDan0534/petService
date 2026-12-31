package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 商家提交退款申诉理由请求体。
 * <p>
 * 宠物已送达/服务中的退款由平台管理员审核；商家查看用户退款原因后可提交申诉理由，
 * 供管理员审核时查看。理由不是可选项，必填并限制长度与 refund_wsh.merchant_reason_wsh 对齐。
 * <p>输入来源：客户端提交的 JSON 请求体；未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED）。
 * <p>校验说明：字段上的校验注解存在，本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class RefundMerchantRejectRequestDTO {
    /** 合法值：非空≤500；约束：注解强制 + Service 再 trim 校验；非法处理：空→400 */
    @Schema(description = "商家申诉理由（必填，会上报给平台管理员审核时查看）")
    @NotBlank(message = "请填写申诉理由")
    @Size(max = 500, message = "申诉理由不能超过 500 个字符")
    private String merchant_reason_wsh;
}
