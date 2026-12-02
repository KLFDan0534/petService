package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 【人工客服分配结果】智能客服转人工时随机分配的客服信息。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ChatAgentAssignDTO {
    /**
     * 用途：客服用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:249-251（随机分配在线客服）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:249-251（随机分配在线客服）。
     */
    @Schema(description = "客服用户ID")
    private Long user_id_wsh;
    /**
     * 用途：客服名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:249-251（随机分配在线客服）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:249-251（随机分配在线客服）。
     */
    @Schema(description = "客服名称")
    private String name_wsh;
    /**
     * 用途：客服头像URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:249-251（随机分配在线客服）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:249-251（随机分配在线客服）。
     */
    @Schema(description = "客服头像URL")
    private String avatar_wsh;
}
