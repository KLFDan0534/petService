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
    /**
     * 用途：未读数量。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/controller/NotificationController.java:84（count 服务端统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/controller/NotificationController.java:84（count 服务端统计）。
     */
    @Schema(description = "未读数量")
    private long count;
}
