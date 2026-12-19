package com.pet.boarding.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import com.pet.qualification.dto.QualificationDTO;
import java.math.BigDecimal;
import java.util.List;

/**
 * 看护者视图对象（面向商家端看护管理页 MerchantKeepers.vue、用户端看护列表 Keepers.vue / 详情 KeeperDetail.vue）。
 *
 * <p>展示用途：展示看护者基本信息、所属商户、评分/接待量、资质，以及（按查询路径）商户距离与最低价。
 * 由服务端组装（{@code KeeperServiceImpl#toKeeperVO}，
 * pet-business/.../boarding/service/impl/KeeperServiceImpl.java:673-692）；本类为只读响应，客户端传值不生效。
 *
 * <p>注意：{@code merchant_name_wsh / min_price_wsh / distance_wsh / merchant_latitude_wsh / merchant_longitude_wsh}
 * 仅特定路径（searchNearby / fillMinServicePrice）赋值，{@code toDTO}（:490-493）路径恒为 null，前端未统一判空。
 *
 * <p>敏感提示：{@code phone_wsh} 为看护者联系电话明文且未脱敏，经公开 GET 接口（{@code GET /api/keepers/**}，
 * SecurityConfig.java:64 permitAll）下发，前端 MerchantKeepers.vue:27 直接展示（P1 风险，未改代码）。
 *
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Getter
@Setter
public class KeeperVO {
    @Schema(description = "本人累计已完成订单数，仅 /me 返回")
    private Long completed_orders_wsh;
    @Schema(description = "本人已完成订单实付总额，仅 /me 返回，不代表个人结算收入")
    private BigDecimal completed_amount_wsh;

    /** 展示含义：看护者 ID。数据来源：{@code k.getId_wsh()}（:675）。计算/格式化：否。null：非 null（DB 主键）。 */
    @Schema(description = "看护者ID")
    private Long id_wsh;
    /** 展示含义：所属商户 ID。数据来源：:676。计算/格式化：否。null：非 null。 */
    @Schema(description = "所属商户ID")
    private Long merchant_id_wsh;
    /**
     * 展示含义：商户名称。
     * 数据来源：仅 {@code searchNearby}（:178）赋值；{@code toKeeperVO}（:674-691）及其他路径无 set。
     * 计算/格式化：否。
     * null 可能性：toDTO 路径（:490-493）恒为 null；前端 Keepers.vue / Dashboard.vue 未判空。
     */
    @Schema(description = "商户名称")
    private String merchant_name_wsh;
    /** 展示含义：关联用户 ID。数据来源：:677。计算/格式化：否。null：非 null。 */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /** 展示含义：看护者姓名。数据来源：:678。计算/格式化：否。null：非 null。 */
    @Schema(description = "看护者姓名")
    private String name_wsh;
    /**
     * 展示含义：看护者联系电话。
     * 数据来源：{@code k.getPhone_wsh()}（:679）原值，未脱敏。
     * 计算/格式化：否（无掩码处理）。
     * null 可能性：可为 null。
     * 敏感提示：P1——手机号经公开 GET /api/keepers/** 明文下发（SecurityConfig.java:64 permitAll，
     * KeeperController 的列表/按商家端点均无鉴权），前端 MerchantKeepers.vue:27 直接展示；如实标注，未改代码。
     * 更正：Dashboard.vue:309-311 显示的是商家电话（merchants 对象），非本字段，不作为此处证据。
     */
    @Schema(description = "联系电话")
    private String phone_wsh;
    /** 展示含义：头像 URL。数据来源：:680。计算/格式化：否。null 可能性：可为 null；前端 Keepers.vue:101 以 v-if 保护。 */
    @Schema(description = "头像URL")
    private String avatar_wsh;
    /** 展示含义：从业年限。数据来源：:681。计算/格式化：否。null：可 null。 */
    @Schema(description = "从业年限")
    private Integer experience_years_wsh;
    /** 展示含义：看护者评分（0~5）。数据来源：:682。计算/格式化：否。null 可能性：可为 null；前端有默认值处理。 */
    @Schema(description = "评分")
    private BigDecimal rating_wsh;
    /** 展示含义：订单完成率（0~100）。数据来源：:683。计算/格式化：否。null 可能性：可为 null；前端 KeeperDetail.vue:273 判空后展示。 */
    @Schema(description = "完成率")
    private BigDecimal completion_rate_wsh;
    /** 展示含义：投诉率。数据来源：:684。计算/格式化：否。null 可能性：可为 null；前端 KeeperDetail.vue:277 判空。 */
    @Schema(description = "投诉率")
    private BigDecimal complaint_rate_wsh;
    /**
     * 展示含义：所属商家在售服务最低价（元），供列表/详情比价。
     * 数据来源：仅 {@code fillMinServicePrice}（:486）赋值。
     * 计算/格式化：是，服务端聚合最低价。
     * null 可能性：未调用该填充方法的路径恒为 null；前端 Keepers.vue:143 / KeeperDetail.vue:65 以 v-if 隐藏。
     */
    @Schema(description = "所属商家在售服务的最低价（元）；无在售服务时为 null")
    private BigDecimal min_price_wsh;
    /** 展示含义：最大可接待宠物数。数据来源：:685。计算/格式化：否。null 可能性：可为 null（ServiceAvailabilityServiceImpl.java:339 判 null 拒绝排期）。 */
    @Schema(description = "最大可接待宠物数")
    private Integer max_pets_wsh;
    /** 展示含义：当前在接待的宠物数。数据来源：:686；另有 OrderServiceImpl.java:2319 回写。计算/格式化：是。null：可为 null；前端未直接消费。 */
    @Schema(description = "当前接待宠物数")
    private Integer current_pets_wsh;
    /** 展示含义：个人简介。数据来源：:687。计算/格式化：否。null：可 null。 */
    @Schema(description = "个人简介")
    private String bio_wsh;
    /**
     * 展示含义：看护者状态。
     * 数据来源：:688 取实体 status_wsh（{@code StatusCode} 常量）。
     * 计算/格式化：否，原值下发。
     * null 可能性：非 null。
     * 状态映射（重要）：后端实际有 0 待审核 / 1 通过可接单 / 2 拒绝 / 3 离线 / 4 忙碌 / 5 辞职 / 6 解雇，
     * 可接单集合 {@code KEEPER_BOOKABLE_STATUSES}=[1,3,4]；但本类旧注释仅写「0 禁用 1 启用」，
     * 与前端不一致：statusMaps.js:41-45 {@code KeeperReviewStatus}={0,1,2}、:47-51 {@code KeeperOnlineStatus}={1,3,4}
     * （均缺 5/6），且 AdminKeepers.vue:14-16 以 v-else 把 3/4/5/6 全显示为「已通过」——存在误展示风险。以 StatusCode 常量为准。
     */
    @Schema(description = "状态：0-禁用 1-启用")
    private Integer status_wsh;
    /**
     * 展示含义：当前用户距看护者（商户）的距离，单位公里，用于附近看护排序展示。
     * 数据来源：仅 {@code searchNearby}（:181）以 Haversine 计算。
     * 计算/格式化：是，Haversine 距离计算。
     * null 可能性：toDTO 路径（:490-493）恒为 null；下游 AgentServiceImpl.java:1026 直接取用未判空。
     */
    @Schema(description = "距离（公里）")
    private Double distance_wsh;
    /**
     * 展示含义：商户纬度（附近搜索定位用）。
     * 数据来源：仅 {@code searchNearby}（:179）。计算/格式化：否。
     * null 可能性：toDTO 路径恒为 null。
     */
    @Schema(description = "商户纬度")
    private BigDecimal merchant_latitude_wsh;
    /**
     * 展示含义：商户经度（附近搜索定位用）。
     * 数据来源：仅 {@code searchNearby}（:180）。计算/格式化：否。
     * null 可能性：toDTO 路径恒为 null。
     */
    @Schema(description = "商户经度")
    private BigDecimal merchant_longitude_wsh;
    /**
     * 展示含义：看护者已通过的资质列表，详情页展示资质标签。
     * 数据来源：{@code qualificationService.listByOwner(..., true)}（:689-690）。
     * 计算/格式化：否。null 可能性：非 null，可为空列表。
     */
    @Schema(description = "资质列表")
    private List<QualificationDTO> qualifications_wsh;
}
