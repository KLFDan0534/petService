package com.pet.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

/**
 * 角色视图对象（面向管理端角色管理页：角色列表展示与「关联用户数」统计）。
 *
 * <p>展示用途：展示角色基本信息及关联用户数量。由 {@code RoleController#list} 组装
 * （pet-system/.../controller/RoleController.java:97-108），为只读响应对象，客户端传值不生效。
 */
@Getter
@Setter
public class RoleVO {
    /** 展示含义：角色 ID。数据来源：{@code r.getId_wsh()}（RoleController.java:100）。计算/格式化：否。null：非 null。 */
    @Schema(description = "角色ID")
    private Long id_wsh;
    /** 展示含义：角色名称。数据来源：:101。计算/格式化：否。null：非 null。 */
    @Schema(description = "角色名称")
    private String name_wsh;
    /**
     * 展示含义：角色编码，前端据此做权限判断。
     * 数据来源：:102 取实体 code_wsh。计算/格式化：否。null 可能性：非 null。
     * 状态映射：如 ADMIN / KEEPER / MERCHANT / OWNER（英文 code，statusMaps.js 无角色映射）。
     */
    @Schema(description = "角色编码")
    private String code_wsh;
    /** 展示含义：角色描述。数据来源：:103。计算/格式化：否。null 可能性：可 null。 */
    @Schema(description = "角色描述")
    private String description_wsh;
    /** 展示含义：角色创建时间。数据来源：:104。计算/格式化：否。null 可能性：可 null（历史数据）。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 展示含义：关联到该角色的用户数，列表展示用。
     * 数据来源：{@code countMap} 由 {@code userRoleMapper} 全量关联统计（RoleController.java:90-96），
     * 取 {@code getOrDefault(id, 0)}（:105）。
     * 计算/格式化：是，多实体（Role + UserRole）聚合。null 可能性：非 null（默认 0）。
     */
    @Schema(description = "用户数量")
    private Integer user_count_wsh;
}
