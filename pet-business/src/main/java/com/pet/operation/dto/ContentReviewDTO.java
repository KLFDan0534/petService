package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 内容审核记录响应，含举报、审核结论与审核人信息。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>审核状态合法值来自 ReviewStatus：pending/approved/rejected；approve/reject 无前置态判断且无 CAS，可对已审核记录反复改写并并发覆盖。
 */
@Data
public class ContentReviewDTO {
    @Schema(description = "审核记录ID")
    private Long id_wsh;
    @Schema(description = "目标类型")
    private String target_type_wsh;
    @Schema(description = "目标ID")
    private Long target_id_wsh;
    @Schema(description = "举报人ID")
    private Long reporter_id_wsh;
    @Schema(description = "举报原因")
    private String reason_wsh;
    @Schema(description = "审核状态")
    private String status_wsh;
    @Schema(description = "审核人ID")
    private Long reviewer_id_wsh;
    @Schema(description = "审核备注")
    private String review_remark_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}