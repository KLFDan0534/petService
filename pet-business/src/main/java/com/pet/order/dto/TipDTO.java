package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 小费数据传输对象
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Data
public class TipDTO {
    /**
     * 用途：小费ID
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "小费ID")
    private Long id_wsh;
    /**
     * 用途：订单ID
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：支付用户ID
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付用户ID")
    private Long from_user_id_wsh;
    /**
     * 用途：接收用户ID
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "接收用户ID")
    private Long to_user_id_wsh;
    /**
     * 用途：小费金额
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "小费金额")
    private BigDecimal amount_wsh;
    /**
     * 用途：小费留言
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "小费留言")
    private String message_wsh;
    /**
     * 用途：打赏人昵称/用户名
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "打赏人昵称/用户名")
    private String from_user_name_wsh;
    /**
     * 用途：收款人昵称/用户名
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "收款人昵称/用户名")
    private String to_user_name_wsh;
    /**
     * 用途：创建时间
     * 输入来源：打赏实体+用户名回填
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}