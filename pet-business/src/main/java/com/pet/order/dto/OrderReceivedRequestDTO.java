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
    /** 约束：注解强制 + Service 后续校验；非法处理：缺→400 */
    @Schema(description = "订单号")
    @NotBlank(message = "订单号不能为空")
    private String order_no_wsh;
    /** 合法值：4位交接码且等于本单；约束：注解强制 + Service 后续校验；非法处理：空→400；错误→400 */
    @Schema(description = "交接码")
    @NotBlank(message = "交接码不能为空")
    private String handover_code_wsh;
    /** 合法值：任意字符串；约束：无长度/范围/白名单约束；非法处理：原样落库 */
    @Schema(description = "接收地址")
    private String received_address_wsh;
    /** 合法值：合法坐标且距送达点≤500m；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：缺/越界→400 */
    @Schema(description = "接收纬度")
    private BigDecimal received_latitude_wsh;
    /** 约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：缺/越界→400 */
    @Schema(description = "接收经度")
    private BigDecimal received_longitude_wsh;
    /** 合法值：任意精度值；约束：无长度/范围/白名单约束；非法处理：原样落库 */
    @Schema(description = "接收定位精度（米）")
    private BigDecimal received_accuracy_wsh;

    @Schema(description = "调试开关：跳过距离校验（需后端开启 allow-debug-skip）")
    private Boolean skip_distance_check_wsh;
}
