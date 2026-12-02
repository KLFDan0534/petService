package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理员启用/停用优惠券模板的请求体；状态取 0/1。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点未加 {@code @Valid}，注解不生效，参数合法性实际由 Service 层校验。
 */
@Getter
@Setter
public class CouponTemplateStatusRequestDTO {
    /**
     * 用途：状态
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:117）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：0-禁用 / 1-启用（来源：CouponServiceImpl.STATUS_DISABLED / STATUS_ENABLED）
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "状态")
    private Integer status_wsh;
}
