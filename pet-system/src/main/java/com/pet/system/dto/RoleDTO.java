package com.pet.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 角色信息响应体（非请求绑定）。
 * <p>
 * 全部字段由服务端从实体构造（AUTO，RoleController 的 entity → DTO 映射）；必填性、合法值、约束不适用，
 * 客户端传值被 IGNORED。
 */
@Data
public class RoleDTO {
    /** 角色ID。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "角色ID")
    private Long id_wsh;
    /** 角色名称。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "角色名称")
    private String name_wsh;
    /** 角色编码。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "角色编码")
    private String code_wsh;
    /** 角色描述。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "角色描述")
    private String description_wsh;
}
