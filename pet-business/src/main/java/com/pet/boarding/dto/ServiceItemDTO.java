package com.pet.boarding.dto;

import lombok.Data;
import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 服务项目数据传输对象
 * @author: wsh
 * @date: 2026/06/24 11:05
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ServiceItemDTO {
    /**
     * 用途：服务ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "服务ID")
    private Long id_wsh;
    /**
     * 用途：商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：服务名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "服务名称")
    private String name_wsh;
    /**
     * 用途：服务类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "服务类型")
    private String type_wsh;
    /**
     * 用途：分类ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "分类ID")
    private Long category_id_wsh;
    /**
     * 用途：分类名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "分类名称")
    private String category_name_wsh;
    /**
     * 用途：服务描述。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "服务描述")
    private String description_wsh;
    /**
     * 用途：价格。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "价格")
    private BigDecimal price_wsh;
    /**
     * 用途：单位。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "单位")
    private String unit_wsh;
    /**
     * 用途：单次服务时长（分钟）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "单次服务时长（分钟）")
    private Integer duration_minutes_wsh;
    /**
     * 用途：interval/slot。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "预约模式（interval/slot）")
    private String booking_mode_wsh;
    /**
     * 用途：由可信图册 URL 覆盖。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "图片")
    private String images_wsh;
    /**
     * 用途：状态。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "状态")
    private Integer status_wsh;
    /**
     * 用途：商家名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "商家名称")
    private String merchant_name_wsh;
    /**
     * 用途：服务评分（评分聚合，无评价为 null）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "服务评分（评分聚合，无评价为 null）")
    private BigDecimal service_rating_wsh;
    /**
     * 用途：服务评价数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "服务评价数")
    private Long service_rating_count_wsh;
    /**
     * 用途：商家评分（评分聚合，无评价为 null）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "商家评分（评分聚合，无评价为 null）")
    private BigDecimal merchant_rating_wsh;
    /**
     * 用途：商家评价数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "商家评价数")
    private Long merchant_rating_count_wsh;
    /**
     * 用途：距离（公里，无定位或商家无坐标时为 null）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "距离（公里，无定位或商家无坐标时为 null）")
    private BigDecimal distance_km_wsh;
    /**
     * 用途：由 updated_at 格式化，供下单版本校验。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceItemServiceImpl.java:327-338,579-610（images 由可信图册覆盖，评分为聚合）。
     */
    @Schema(description = "服务版本（由服务更新时间生成，仅供变化检测）")
    private String service_version_wsh;
}
