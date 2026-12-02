package com.pet.boarding.dto;

import lombok.Data;
import com.pet.qualification.dto.QualificationDTO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商家数据传输对象
 * @author: wsh
 * @date: 2026/06/24 11:05
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>store_mode_wsh 来源 MerchantStoreConstants；store_status_wsh 为服务端实时推导（STATUS_OPEN=1 营业、STATUS_CLOSED=0 关店）。
 */
@Data
public class MerchantDTO {
    /**
     * 用途：商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "商家ID")
    private Long id_wsh;
    /**
     * 用途：用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：商家名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "商家名称")
    private String name_wsh;
    /**
     * 用途：手机号。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "手机号")
    private String phone_wsh;
    /**
     * 用途：地址。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "地址")
    private String address_wsh;
    /**
     * 用途：纬度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;
    /**
     * 用途：经度。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;
    /**
     * 用途：描述。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "描述")
    private String description_wsh;
    /**
     * 用途：营业执照。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "营业执照")
    private String business_license_wsh;
    /**
     * 用途：评分。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "评分")
    private BigDecimal rating_wsh;
    /**
     * 用途：距离(公里)。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "距离(公里)")
    private Double distance_wsh;
    /**
     * 用途：状态。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "状态")
    private Integer status_wsh;
    /**
     * 用途：MODE_AUTO=0 / MANUAL_OPEN=1 / MANUAL_CLOSED=2。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "店铺模式")
    private Integer store_mode_wsh;
    /**
     * 用途：实时推导 STATUS_OPEN=1 / CLOSED=0。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "店铺状态")
    private Integer store_status_wsh;
    /**
     * 用途：是否接受未来预约: 0-关闭 1-开启。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "是否接受未来预约: 0-关闭 1-开启")
    private Integer future_booking_enabled_wsh;
    /**
     * 用途：店主昵称(店铺归属人)。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "店主昵称(店铺归属人)")
    private String owner_name_wsh;
    /**
     * 用途：店主头像URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "店主头像URL")
    private String owner_avatar_wsh;
    /**
     * 用途：店主看护者主页ID(店主同时是看护者时非空)。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "店主看护者主页ID(店主同时是看护者时非空)")
    private Long owner_keeper_id_wsh;
    /**
     * 用途：资质列表。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "资质列表")
    private List<QualificationDTO> qualifications_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:234-251,267-278（owner_* 与 qualificati...。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
