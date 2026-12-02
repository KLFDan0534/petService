package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 看护者凭交接码接收宠物（确认送达）的请求体；附带接收定位信息供距离校验。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class OrderReceivedRequestDTO {
    /**
     * 用途：订单号
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:549）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：非空
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400
     */
    @Schema(description = "订单号")
    @NotBlank(message = "订单号不能为空")
    private String order_no_wsh;
    /**
     * 用途：交接码
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:549）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：4位交接码且等于本单
     * 约束：注解强制 + Service 后续校验
     * 非法处理：空→400；错误→400
     */
    @Schema(description = "交接码")
    @NotBlank(message = "交接码不能为空")
    private String handover_code_wsh;
    /**
     * 用途：接收地址
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:549）
     * 必填性：无校验（FREE）
     * 合法值：任意字符串
     * 约束：无长度/范围/白名单约束
     * 非法处理：原样落库
     */
    @Schema(description = "接收地址")
    private String received_address_wsh;
    /**
     * 用途：接收纬度
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:549）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：合法坐标且距送达点≤500m
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：缺/越界→400
     */
    @Schema(description = "接收纬度")
    private BigDecimal received_latitude_wsh;
    /**
     * 用途：接收经度
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:549）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：同上
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：缺/越界→400
     */
    @Schema(description = "接收经度")
    private BigDecimal received_longitude_wsh;
    /**
     * 用途：接收定位精度（米）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:549）
     * 必填性：无校验（FREE）
     * 合法值：任意精度值
     * 约束：无长度/范围/白名单约束
     * 非法处理：原样落库
     */
    @Schema(description = "接收定位精度（米）")
    private BigDecimal received_accuracy_wsh;

    /**
     * 用途：调试用开关（跳过距离校验）；客户端传值被服务端完全忽略（IGNORED）。
     * 服务端已不再读取本字段，是否跳过距离校验只由后端配置
     * pet-admin/application.yml 的 ORDER_HANDOVER_ALLOW_DEBUG_SKIP（默认 true）决定；
     * 前端无提交点，仍按正常流程校验距离。
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:549）
     * 必填性：无校验；客户端传值被忽略（IGNORED）
     * 合法值：不适用（客户端传值不参与任何计算）
     * 约束：无约束；服务端只读配置，客户端值不参与校验
     * 非法处理：客户端传值完全被忽略；仅配置值影响校验流程
     */
    @Schema(description = "调试开关：跳过距离校验（需后端开启 allow-debug-skip）")
    private Boolean skip_distance_check_wsh;
}
