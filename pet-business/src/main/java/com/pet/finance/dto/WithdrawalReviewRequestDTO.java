package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 提现审核请求 DTO：管理员 POST /api/withdrawals/{id}/approve 与 /reject 的可选备注。
 * 使用场景：提现审核；Controller 使用 @RequestBody(required=false) 且未加 @Valid，DTO 注解（若有）不生效，是否生效取决于调用方 @Valid。
 * 注意：未知 JSON 字段按框架默认 IGNORED；body 为 null 时 Spring 不报错，Controller 显式传 null 备注（X-06b）。
 */
@Getter
@Setter
public class WithdrawalReviewRequestDTO {
    /** 用途：审核备注，写入提现记录 remark。来源：客户端 JSON（body 可选）。必填：无校验（FREE）；无请求体时为 null。合法值：任意字符串或 null。约束：无白名单/长度校验。非法处理：无拒绝，原样入库。 */
    @Schema(description = "审核备注")
    private String remark_wsh;
}
