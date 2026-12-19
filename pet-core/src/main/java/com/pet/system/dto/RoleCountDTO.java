package com.pet.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 角色数量聚合结果（响应对象，非请求绑定）。
 * <p>
 * 全部字段由服务端 COUNT 聚合生成（AUTO，RoleController.java:76-83）；必填性、合法值、约束不适用，
 * 客户端传值被 IGNORED。
 */
@Getter
@Setter
public class RoleCountDTO {
    /** 角色编码。来源：服务端聚合结果（AUTO，作为分组键）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "角色编码")
    private String roleCode;
    /** 角色数量。来源：服务端 COUNT 聚合（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "角色数量")
    private long count;
}
