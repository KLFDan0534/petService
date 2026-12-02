package com.pet.boarding.dto;

import lombok.Data;
import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 地址数据传输对象
 * @author: wsh
 * @date: 2026/06/24 11:05
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class AddressDTO {
    /**
     * 用途：地址ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "地址ID")
    private Long id_wsh;
    /**
     * 用途：用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：地址标签。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "地址标签")
    private String label_wsh;
    /**
     * 用途：联系人姓名。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "联系人姓名")
    private String name_wsh;
    /**
     * 用途：联系电话。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "联系电话")
    private String phone_wsh;
    /**
     * 用途：地址。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "地址")
    private String address_wsh;
    /**
     * 用途：详细地址。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "详细地址")
    private String detail_wsh;
    /**
     * 用途：纬度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;
    /**
     * 用途：经度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;
    /**
     * 用途：是否默认。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:162-171（entity → DTO 逐字段 set）。
     */
    @Schema(description = "是否默认")
    private Integer is_default_wsh;
}