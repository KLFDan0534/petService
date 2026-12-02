package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 【业务模块】投诉可选目标列表
 * 业务作用：返回当前用户可投诉/举报的对象（订单、商家、寄养师），
 * 前端渲染成选择列表，用户无需手填任何 ID。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ComplaintTargetsDTO {

    /**
     * 用途：可投诉的订单列表。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
     */
    @Schema(description = "可投诉的订单列表")
    private List<OrderTarget> orders_wsh;

    /**
     * 用途：可投诉的商家列表（我消费过的商家）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
     */
    @Schema(description = "可投诉的商家列表（我消费过的商家）")
    private List<MerchantTarget> merchants_wsh;

    /**
     * 用途：可投诉的寄养师列表（服务过我的寄养师）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
     */
    @Schema(description = "可投诉的寄养师列表（服务过我的寄养师）")
    private List<KeeperTarget> keepers_wsh;

    @Data
    public static class OrderTarget {
        /**
         * 用途：订单ID。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "订单ID")
        private Long id_wsh;
        /**
         * 用途：订单号。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "订单号")
        private String order_no_wsh;
        /**
         * 用途：订单状态。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "订单状态")
        private String status_wsh;
        /**
         * 用途：所属商家ID。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "所属商家ID")
        private Long merchant_id_wsh;
        /**
         * 用途：所属商家名称。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "所属商家名称")
        private String merchant_name_wsh;
        /**
         * 用途：寄养师ID。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "寄养师ID")
        private Long keeper_id_wsh;
        /**
         * 用途：寄养师名称。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "寄养师名称")
        private String keeper_name_wsh;
        /**
         * 用途：创建时间。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "创建时间")
        private LocalDateTime created_at_wsh;
    }

    @Data
    public static class MerchantTarget {
        /**
         * 用途：商家ID。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "商家ID")
        private Long id_wsh;
        /**
         * 用途：商家名称。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "商家名称")
        private String name_wsh;
        /**
         * 用途：我的下单次数。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "我的下单次数")
        private Long order_count_wsh;
        /**
         * 用途：最近下单时间。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "最近下单时间")
        private LocalDateTime last_order_at_wsh;
    }

    @Data
    public static class KeeperTarget {
        /**
         * 用途：寄养师ID。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "寄养师ID")
        private Long id_wsh;
        /**
         * 用途：寄养师名称。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "寄养师名称")
        private String name_wsh;
        /**
         * 用途：所属商家ID。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "所属商家ID")
        private Long merchant_id_wsh;
        /**
         * 用途：所属商家名称。
         * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
         * 必填性：不适用（响应字段，由服务端生成/派生）。
         * 合法值：服务端生成/派生。
         * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）
         * 非法处理：不适用：响应字段，客户端传值不生效。
         * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:260-333（按当前用户可投诉对象生成）。
         */
        @Schema(description = "所属商家名称")
        private String merchant_name_wsh;
    }
}
