package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 创建支付单的请求体；可用订单 ID 或订单号定位，支付方式默认 balance。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点未加 {@code @Valid}，注解不生效，参数合法性实际由 Service 层校验。
 */
@Data
public class PaymentCreateRequestDTO {
    /**
     * 用途：订单ID
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，PaymentController.java:57）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：存在且属本人
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：有值时优先；非法→404
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：订单号
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，PaymentController.java:57）
     * 必填性：无强制注解；仅 trim/默认值兜底（SOFT）
     * 合法值：trim 后订单号
     * 约束：仅长度/默认值兜底，无强制校验
     * 非法处理：首尾空格被 trim；空→404
     */
    @Schema(description = "订单号")
    private String order_no_wsh;

    @Schema(description = "支付方式：balance/wechat/alipay；用户主动支付仅支持balance")
    private String method_wsh = "balance";

    /**
     * 业务作用：返回 trim 后的订单号，避免首尾空格导致按订单号查询失败。
     * 数据处理：null 返回 null，否则返回 trim 后的值。
     * 业务规则：不做空串转 null 的处理。
     * 注意事项：类上有 @Data，本方法显式覆盖了 Lombok 生成的同名 getter。
     */
    public String getOrder_no_wsh() {
        return order_no_wsh == null ? null : order_no_wsh.trim();
    }

    /**
     * 业务作用：返回 trim 后的支付方式，空值统一缺省为 balance。
     * 数据处理：null 或空白返回 "balance"，否则返回 trim 后的值。
     * 业务规则：字段默认值本身就是 balance，本方法再兜底一次。
     * 注意事项：只做 trim 与缺省，不校验是否属于合法渠道，合法性由服务层判断。
     */
    public String getMethod_wsh() {
        return method_wsh == null || method_wsh.isBlank() ? "balance" : method_wsh.trim();
    }
}
