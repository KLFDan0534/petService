package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 服务产品公开详情投影（面向用户端服务详情页 ServiceDetail.vue，匿名可见）。
 * <p>
 * 展示用途：白名单投影，仅暴露匿名用户可查看的字段：基础信息、可信图册、评分聚合、版本与可预约性标记；
 * 不返回 raw images_wsh、内部状态、逻辑删除等字段。由服务端组装的只读响应
 * （{@code ServiceItemServiceImpl#getPublicDetail}，
 * pet-business/.../boarding/service/impl/ServiceItemServiceImpl.java:636-680），客户端传值不生效。
 * <p>注意 {@code bookable_reason_wsh} 为英文原因码，前端未映射中文文案。
 */
@Data
public class ServiceProductDetailVO {
    /**
     * 展示含义：服务 ID，前端据此下单/收藏。数据来源：{@code ServiceItemServiceImpl} :644 取实体 id。计算/格式化：否。null：非 null（DB 主键）。
     */
    @Schema(description = "服务ID")
    private Long id_wsh;
    /**
     * 展示含义：提供该服务的商家 ID。数据来源：:645。计算/格式化：否。null：非 null。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 展示含义：商家名称，详情页展示门店信息。数据来源：{@code merchant != null ? ... : null}（:646）。
     * 计算/格式化：否。null 可能性：可为 null（商家被删，但 :705-708 审核校验通常拦下）；前端需判空。
     */
    @Schema(description = "商家名称")
    private String merchant_name_wsh;
    /**
     * 展示含义：服务名称。数据来源：:647。计算/格式化：否。null：非 null。
     */
    @Schema(description = "服务名称")
    private String name_wsh;
    /**
     * 展示含义：服务分类编码（如 boarding）。数据来源：:648。计算/格式化：否。null：可 null。
     */
    @Schema(description = "服务分类编码")
    private String type_wsh;
    /**
     * 展示含义：分类 ID。数据来源：:649。计算/格式化：否。
     * null 可能性：可为 null（历史服务未关联分类，:709 允许）。
     */
    @Schema(description = "分类ID")
    private Long category_id_wsh;
    /**
     * 展示含义：分类名称。数据来源：{@code category != null ? ... : null}（:650）。计算/格式化：否。
     * null 可能性：可为 null（同上）；前端需判空。
     */
    @Schema(description = "分类名称")
    private String category_name_wsh;
    /**
     * 展示含义：服务描述文本。数据来源：:651。计算/格式化：否。null：可 null。
     */
    @Schema(description = "服务描述")
    private String description_wsh;
    /**
     * 展示含义：服务单价（元）。数据来源：:652 取实体 price_wsh。计算/格式化：否，实体价格原值。
     * null 可能性：可为 null（未定价）；前端 ServiceDetail.vue:59 判 rating 后才展示价格区。
     */
    @Schema(description = "价格")
    private BigDecimal price_wsh;
    /**
     * 展示含义：计费单位（原值，可能是历史非法值或 null）。数据来源：:653；服务端不再静默兜底（注释 :654-655）。
     * 计算/格式化：否，原值透传。
     * null 可能性：可为 null；前端按「历史/未确认单位」处理。
     * 状态映射：night / session / hour，历史非法值原样下发，前端 ServiceDetail 据此判断能否下单。
     */
    @Schema(description = "计费单位")
    private String unit_wsh;
    /**
     * 展示含义：单次服务时长（分钟）。数据来源：{@code service.duration != null ? 原值 : fallbackDuration}（:659-661）。
     * 计算/格式化：是，非法单位时取服务端兜底。null 可能性：可为 null（非法单位时 fallbackDuration=null）。
     */
    @Schema(description = "单次服务时长（分钟）")
    private Integer duration_minutes_wsh;
    /**
     * 展示含义：预约模式。数据来源：{@code service.booking_mode != null ? 原值 : fallbackMode}（:662-664）。
     * 计算/格式化：是，非法单位时取服务端兜底。
     * null 可能性：可为 null；状态映射：interval（按夜连续区间）/ slot（按时长槽位），前端 CreateOrderDialog 据此分支。
     */
    @Schema(description = "预约模式：interval（按夜连续区间）/ slot（按时长槽位）")
    private String booking_mode_wsh;
    /**
     * 展示含义：服务版本串（由更新时间格式化），下单时回传做快照一致性校验。
     * 数据来源：{@code ServiceVersions.format(service.getUpdated_at_wsh())}（:665）。
     * 计算/格式化：是，服务端格式化。
     * null 可能性：updated_at 为 null 时可为 null；前端 CreateOrderDialog.vue:657,1029 消费并回传。
     */
    @Schema(description = "服务版本（由更新时间生成，供下单校验）")
    private String service_version_wsh;
    /**
     * 展示含义：服务评分（1 位小数）。数据来源：{@code stats.avgScore()}（:670），仅 stats!=null 时 set。
     * 计算/格式化：是，聚合评分（0~5）。
     * null 可能性：可为 null（无评价）；前端 ServiceDetail.vue:60 以 service_rating_count_wsh 作 v-if 保护。
     */
    @Schema(description = "服务评分（无评价为 null）")
    private BigDecimal service_rating_wsh;
    /**
     * 展示含义：服务评价数。数据来源：{@code stats.count()}（:671）或 {@code 0L}（:673）。
     * 计算/格式化：是，聚合计数。null 可能性：非 null；前端 ServiceDetail.vue:59 判真后展示评分区。
     */
    @Schema(description = "服务评价数")
    private Long service_rating_count_wsh;
    /**
     * 展示含义：当前服务是否可以预约下单。数据来源：{@code reason == null}（:677），判定见 {@code bookableReason}（:757-765）。
     * 计算/格式化：是，服务端判定。null 可能性：非 null；前端 ServiceDetail.spec.js:62 等消费。
     */
    @Schema(description = "当前是否可预约（night 单位且商家开放未来预约）")
    private Boolean bookable_wsh;
    /**
     * 展示含义：不可预约的原因码；可预约时为 null。
     * 数据来源：{@code bookableReason}（:757-765）生成（:678）。
     * 计算/格式化：是，服务端生成英文原因码。
     * null 可能性：可预约时为 null；前端未映射中文文案。
     * 状态映射：FUTURE_BOOKING_DISABLED / UNSUPPORTED_SERVICE_UNIT（statusMaps.js 无对应映射）。
     */
    @Schema(description = "不可预约原因标识（可预约时为 null）")
    private String bookable_reason_wsh;
    /**
     * 展示含义：可信图片 URL 图册，详情页轮播展示。
     * 数据来源：{@code resolvePublicMedia}（:666,733-754），仅保留 MinIO 受管或解析到内部文件记录的历史值。
     * 计算/格式化：是，服务端过滤外部/=data/协议相对地址后下发。
     * null 可能性：非 null，但可为空列表（无图）；前端 ServiceDetail.vue:271 按 is_cover_wsh 找封面。
     */
    @Schema(description = "有序图册（可信URL）")
    private List<ServiceProductMediaVO> media_wsh;
}
