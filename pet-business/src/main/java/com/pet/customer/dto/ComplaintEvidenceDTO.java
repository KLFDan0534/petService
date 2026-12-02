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
    /**
     * 用途：投诉信息。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830。
     */
    @Schema(description = "投诉信息")
    private ComplaintDTO complaint_wsh;
    /**
     * 用途：证据摘要。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830。
     */
    @Schema(description = "证据摘要")
    private ComplaintEvidenceSummaryDTO summary_wsh;
    /**
     * 用途：聊天消息列表。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830。
     */
    @Schema(description = "聊天消息列表")
    private List<ChatMessageDTO> chat_messages_wsh;
    /**
     * 用途：服务记录列表。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:756,810-830。
     */
    @Schema(description = "服务记录列表")
    private List<CareRecordDTO> care_records_wsh;
}
