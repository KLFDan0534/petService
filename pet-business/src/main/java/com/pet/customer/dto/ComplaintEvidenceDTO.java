package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.pet.pet.dto.CareRecordDTO;
import lombok.Data;

import java.util.List;

/**
 * 投诉举证材料响应，含投诉信息、证据摘要、聊天消息与服务记录。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ComplaintEvidenceDTO {
    @Schema(description = "投诉信息")
    private ComplaintDTO complaint_wsh;
    @Schema(description = "证据摘要")
    private ComplaintEvidenceSummaryDTO summary_wsh;
    @Schema(description = "聊天消息列表")
    private List<ChatMessageDTO> chat_messages_wsh;
    @Schema(description = "服务记录列表")
    private List<CareRecordDTO> care_records_wsh;
}
