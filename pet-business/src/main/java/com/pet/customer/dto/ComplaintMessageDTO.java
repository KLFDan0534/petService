package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 投诉沟通消息响应。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ComplaintMessageDTO {
    @Schema(description = "投诉留言公开编号，历史记录沿用合表前的编号")
    private Long id_wsh;
    @Schema(description = "所属投诉的公开编号")
    private Long complaint_id_wsh;
    @Schema(description = "发送人ID")
    private Long from_user_id_wsh;
    @Schema(description = "发送人名称")
    private String from_user_name_wsh;
    @Schema(description = "接收人ID")
    private Long to_user_id_wsh;
    @Schema(description = "消息内容")
    private String content_wsh;
    @Schema(description = "图片附件URL")
    private String file_url_wsh;
    @Schema(description = "是否已读")
    private Integer is_read_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
