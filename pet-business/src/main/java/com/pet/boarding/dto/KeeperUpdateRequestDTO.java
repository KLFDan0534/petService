package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 更新看护者档案请求，仅非 null 字段覆盖；status_wsh 当前未被读取。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>注意：status_wsh 虽在本 DTO 中声明，但 KeeperServiceImpl.update 未读取该字段，提交后不落库（IGNORED）；状态变更应走专用端点。
 */
@Getter
@Setter
public class KeeperUpdateRequestDTO {
    /**
     * 用途：看护者名称。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：status_wsh 未读取）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：status_wsh 未读取）。
     */
    @Schema(description = "看护者名称")
    private String name_wsh;

    /**
     * 用途：手机号。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：status_wsh 未读取）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：status_wsh 未读取）。
     */
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 用途：头像。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：status_wsh 未读取）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：status_wsh 未读取）。
     */
    @Schema(description = "头像")
    private String avatar_wsh;

    /**
     * 用途：从业经验年数。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：status_wsh 未读取）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：status_wsh 未读取）。
     */
    @Schema(description = "从业经验年数")
    private Integer experience_years_wsh;

    /**
     * 用途：最大接单数量。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：status_wsh 未读取）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：status_wsh 未读取）。
     */
    @Schema(description = "最大接单数量")
    private Integer max_pets_wsh;

    /**
     * 用途：简介。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：status_wsh 未读取）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：status_wsh 未读取）。
     */
    @Schema(description = "简介")
    private String bio_wsh;

    /**
     * 用途：状态字段（DTO 声明，update 未读取；改状态走 dedicated 端点）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：status_wsh 未读取）
     * 非法处理：Service 未读取，不落库（IGNORED）。
     * 来源：status_wsh 未读取）。
     * 状态语义同上（DB 注释 0=offline/1=online 与 StatusCode 0..6 冲突，前端缺 5/6 映射）；但本端点未读取该字段，提交后 IGNORED。
     */
    @Schema(description = "状态")
    private Integer status_wsh;
}
