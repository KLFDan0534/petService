package com.pet.fulfillment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发送订单消息请求
 * @author: wsh
 * @date: 2026/06/24 11:05
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点未加 {@code @Valid}，注解不生效，参数合法性实际由 Service 层校验。
 */
@Data
public class SendOrderMessageRequestDTO {
    /**
     * 用途：目标用户ID
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，OrderFulfillmentController.java:236）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：订单参与方且非自己
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "目标用户ID")
    private Long to_user_id_wsh;
    /**
     * 用途：消息内容
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，OrderFulfillmentController.java:236）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：与 file_url 不可同时为空
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：同时空→400
     */
    @Schema(description = "消息内容")
    private String content_wsh;
    /**
     * 用途：消息类型
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，OrderFulfillmentController.java:236）
     * 必填性：无强制注解；仅 trim/默认值兜底（SOFT）
     * 合法值：text/image（来源：Service；无白名单，未知值原样入库）
     * 约束：仅长度/默认值兜底，无强制校验
     * 非法处理：未知值原样入库（无白名单）
     */
    @Schema(description = "消息类型")
    private String type_wsh;
    /**
     * 用途：文件URL
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，OrderFulfillmentController.java:236）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：与 content 不可同时为空
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：同时空→400
     */
    @Schema(description = "文件URL")
    private String file_url_wsh;
}
