package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 执行支付的请求体；仅携带支付单号。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点未加 {@code @Valid}，注解不生效，参数合法性实际由 Service 层校验。
 */
@Data
public class PaymentPayRequestDTO {
    /**
     * 用途：支付单号
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，PaymentController.java:86）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：trim 后非空支付单号
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：空→400；不存在→404
     */
    @Schema(description = "支付单号")
    private String pay_no_wsh;

    /**
     * 业务作用：返回去除首尾空白后的支付单号。
     * 数据处理：null 原样返回 null，否则返回 trim 结果。
     * 业务规则：空白字符一律剔除，避免按单号精确匹配时查不到记录。
     * 注意事项：手写 getter 覆盖了 Lombok @Data 生成的默认实现，二者签名一致，不要重复生成。
     */
    public String getPay_no_wsh() {
        return pay_no_wsh == null ? null : pay_no_wsh.trim();
    }
}
