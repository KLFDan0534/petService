package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 未读数量响应，由服务端统计。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Getter
@Setter
@AllArgsConstructor
public class UnreadCountResponseDTO {
    @Schema(description = "未读数量")
    private long count;
}
