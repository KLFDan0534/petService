package com.pet.order.dto;

import com.pet.boarding.dto.AddressCreateRequestDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 创建寄养/服务订单的请求体；与价格预览请求同构，额外要求联系人等落单必需字段。服务端根据服务确定门店和交接地点，并重新计价。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 * <p>自动字段说明：服务端确用 BeanUtils.copyProperties 全量拷贝本 DTO 到订单实体（OrderServiceImpl.java:497），
 * 但本 DTO 不含 id_wsh/created_at_wsh/status_wsh 等自动字段，客户端无法覆盖它们；
 * 订单号、状态、金额等随后由服务端权威生成或覆盖（OrderServiceImpl.java:500-535）。
 */
@Getter
@Setter
public class OrderCreateRequestDTO {
    /** 合法值：存在且属于当前用户；约束：注解强制 + Service 后续校验；非法处理：缺→@Valid 400；非本人→Service 403 */
    @Schema(description = "宠物ID")
    @NotNull(message = "宠物ID不能为空")
    private Long pet_id_wsh;
    /** 合法值：须等于服务归属商家；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：不一致→BusinessException 400；不一致时经 BusinessException(400, errorCode, ...) 拒绝，返回 400 */
    @Schema(description = "商家ID（兼容窗口内的旧客户端字段；商家由服务端根据服务派生，本字段不参与商家选择，不一致时拒绝）")
    private Long merchant_id_wsh;
    /** 合法值：可下单服务；约束：注解强制 + Service 后续校验；非法处理：缺→400；下架→400 */
    @Schema(description = "服务ID（产品预订必填；服务端根据服务派生商家与价格）")
    @NotNull(message = "服务ID不能为空")
    private Long service_id_wsh;
    /** 合法值：与 updated_at 格式化一致；空跳过；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：不一致→PRICE_CHANGED 400 */
    @Schema(description = "服务版本（来自服务详情/可预约性响应；为空时跳过版本校验，兼容旧客户端）")
    private String service_version_wsh;
    /** 合法值：等于服务单价；空跳过；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：不一致→PRICE_CHANGED 400 */
    @Schema(description = "客户端期望的单价（可选；有值时服务端必须与服务单价一致，否则 PRICE_CHANGED）")
    private BigDecimal expected_unit_price_wsh;

    @Schema(description = "用户确认的应付金额，仅用于与服务端重算结果比对")
    private BigDecimal expected_final_amount_wsh;
    /** 合法值：本人可用券；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：非法→400/404 */
    @Schema(description = "用户优惠券ID")
    private Long user_coupon_id_wsh;
    /** 合法值：night 必填且=送达日；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：缺/不一致→400 */
    @Schema(description = "开始日期（night 模式必填；session/hour 可省略，由服务端根据开始时间推导）")
    private LocalDate start_date_wsh;
    /** 合法值：night=入住日+夜数；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：不一致→400 */
    @Schema(description = "结束日期（night 模式必填；session/hour 由服务端按开始时间+时长计算，客户端可提交做一致性校验）")
    private LocalDate end_date_wsh;
    /** 合法值：session/hour 必填且晚于当前；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：缺/已过→400 */
    @Schema(description = "服务开始时间（session/hour 模式必填，来自可用性槽位；服务端据此计算结束时间）")
    private LocalDateTime start_time_wsh;
    /** 合法值：须等于服务端计算结束时刻；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：不一致→400 */
    @Schema(description = "客户端提交的服务结束时间（可选；仅做一致性校验，最终以服务端计算为准）")
    private LocalDateTime end_time_wsh;
    /** 合法值：night/session/hour（服务端以服务记录为准）；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：非法/不一致→400 */
    @Schema(description = "仅 night/session/hour，服务端以服务记录为准")
    @Size(max = 20, message = "计费单位不能超过20个字符")
    private String billing_unit_wsh;
    /** 合法值：session=1；hour≥1且总时长≤24h；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：非法→400 */
    @Schema(description = "计费数量（可选；night=夜数、session=1、hour=槽位数，服务端重算校验）")
    private Integer quantity_wsh;
    /** 合法值：night=入住当天且晚于当前；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：非法→400；落库用服务端值 */
    @Schema(description = "预约到店时间")
    private LocalDateTime delivery_time_wsh;
    /** 合法值：服务端=deliveryTime；非法处理：客户端值被覆盖 */
    @Schema(description = "接收人可用开始时间")
    private LocalDateTime receiver_available_start_wsh;
    /** 合法值：服务端=deliveryTime+10分钟；非法处理：客户端值被覆盖 */
    @Schema(description = "接收人可用结束时间")
    private LocalDateTime receiver_available_end_wsh;
    /** 合法值：非空≤50；约束：注解强制 + Service 后续校验；非法处理：缺→@Valid 400 */
    @Schema(description = "联系人姓名")
    @NotBlank(message = "联系人姓名不能为空")
    @Size(max = 50, message = "联系人姓名不能超过50个字符")
    private String emergency_contact_name_wsh;
    @Schema(description = "联系电话，至少6位数字，最多20个字符")
    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = AddressCreateRequestDTO.PHONE_PATTERN, message = "联系电话须含至少6位数字，最多20个字符")
    private String emergency_contact_phone_wsh;
    /** 合法值：离店当天且晚于送达；约束：Service 二次校验（归属/白名单/一致性校验）；非法处理：非法→400 */
    @Schema(description = "接宠时间")
    private LocalDateTime pickup_time_wsh;
    /** 合法值：≤200字符；约束：仅长度/默认值兜底，无强制校验；非法处理：超限→400 */
    @Schema(description = "备注")
    @Size(max = 200, message = "备注不能超过200个字符")
    private String remark_wsh;
}
