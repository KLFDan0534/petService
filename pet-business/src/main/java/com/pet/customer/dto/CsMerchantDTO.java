package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 【客服服务商家】客服当前服务的一家商家及其待办数量。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>merchant_status_wsh 为商家审核状态（StatusCode：0=待审核、1=通过、2=拒绝）。
 */
@Data
public class CsMerchantDTO {
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    @Schema(description = "商家名称")
    private String merchant_name_wsh;
    @Schema(description = "商家状态")
    private Integer merchant_status_wsh;
    @Schema(description = "该商家待处理工单数")
    private long pending_ticket_count_wsh;
    @Schema(description = "该商家待处理投诉数")
    private long pending_complaint_count_wsh;
}
