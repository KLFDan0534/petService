package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家客服入驻记录响应，含审核信息与审核流状态。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class MerchantCustomerServiceDTO {
    /**
     * 用途：记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "记录ID")
    private Long id_wsh;
    /**
     * 用途：商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：商家名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "商家名称")
    private String merchant_name_wsh;
    /**
     * 用途：用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：用户名。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "用户名")
    private String username_wsh;
    /**
     * 用途：昵称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "昵称")
    private String nickname_wsh;
    /**
     * 用途：申请备注。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "申请备注")
    private String applicant_note_wsh;
    /**
     * 用途：审核备注。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "审核备注")
    private String review_note_wsh;
    /**
     * 用途：pending/approved/rejected/resigned/terminated（服务端审核流固定）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "状态")
    private String status_wsh;
    /**
     * 用途：审核人ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "审核人ID")
    private Long reviewer_id_wsh;
    /**
     * 用途：审核时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "审核时间")
    private LocalDateTime reviewed_at_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：更新时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/MerchantCustomerServiceServiceImpl.java:417-438。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
