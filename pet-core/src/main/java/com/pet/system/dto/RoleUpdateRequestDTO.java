package com.pet.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 更新角色请求体（管理员端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody}）。该端点未加 {@code @Valid}，本类字段均无校验注解；
 * 若后续加注解，其生效取决于调用方是否补上 {@code @Valid}。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO、不落库。
 * 非法处理：服务端显式拦截客服角色编码（CUSTOMER_SERVICE）→ 400；其余值原样 STORED。
 */
@Getter
@Setter
public class RoleUpdateRequestDTO {
    /**
     * 用途：角色名称。
     * 来源：客户端 JSON；必填性：FREE（无注解，且端点无 {@code @Valid}）；合法值：无校验（待确认）；
     * 约束：无；非法处理：原样使用/落库（STORED）。
     */
    @Schema(description = "角色名称")
    private String name_wsh;
    /**
     * 用途：角色编码。
     * 来源：客户端 JSON；必填性：LOGICAL（Service 显式校验，非注解强制）；
     * 合法值：除 {@code CUSTOMER_SERVICE} 外的任意编码；约束：禁止手工授予/改为客服角色；
     * 非法处理：命中 CUSTOMER_SERVICE → 400（:180-182），其余原样 STORED。
     */
    @Schema(description = "角色编码")
    private String code_wsh;
    /**
     * 用途：角色描述。
     * 来源：客户端 JSON；必填性：FREE（无注解，且端点无 {@code @Valid}）；合法值：无校验（待确认）；
     * 约束：无；非法处理：原样使用/落库（STORED）。
     */
    @Schema(description = "角色描述")
    private String description_wsh;
}
