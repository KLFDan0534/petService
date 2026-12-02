package com.pet.fulfillment.vo;

import com.pet.fulfillment.dto.DailyStatusDTO;
import com.pet.order.dto.OrderDTO;
import com.pet.pet.dto.CareRecordDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

/**
 * 订单履约总览视图对象（面向履约详情页：展示订单详情、当前用户角色、关联方 ID 与护理/日报时间线）。
 *
 * <p>展示用途：一屏聚合订单履约所需的全部信息。由服务端多实体装配
 * （{@code OrderFulfillmentServiceImpl}，pet-business/.../fulfillment/service/impl/OrderFulfillmentServiceImpl.java:120-142）：
 * PetOrder 实体逐字段 set → OrderDTO（:120-133），role_wsh 取权限上下文，timeline 取护理记录，daily_status 取日报上传状态。
 * 为只读响应对象，客户端传值不生效。
 *
 * <p>注意（03 报告）：本类全部 7 个字段在 frontend/src 中均未消费，接口疑似预留/未接入；
 * 各关联方 ID 在历史订单/记录被删时可为 null，前端如接入需判空。
 */
@Getter
@Setter
public class OrderFulfillmentOverviewVO {
    /**
     * 展示含义：订单详情（多字段手工装配，见 OrderDTO）。
     * 数据来源：{@code PetOrder} 实体逐字段 set（OrderFulfillmentServiceImpl.java:120-133）。
     * 计算/格式化：是，DTO 投影。null 可能性：非 null（权限校验通过后）。
     * 状态映射：内部 OrderDTO.status_wsh 为小写串 pending/paid/.../refunded，与 statusMaps.js:2-12 {@code OrderStatus}（同小写键）一致。
     */
    @Schema(description = "订单信息")
    private OrderDTO order_wsh;
    /**
     * 展示含义：当前用户相对该订单的角色，用于决定前端展示哪些操作按钮。
     * 数据来源：{@code access.roleName()}（:134）→ {@code admin/owner/keeper/merchant/unknown}（:749-755）。
     * 计算/格式化：是，服务端权限判定。
     * null 可能性：非 null（至少 unknown）。
     * 状态映射：5 个小写英文枚举串，statusMaps.js 无对应映射、前端未消费。
     */
    @Schema(description = "当前用户角色")
    private String role_wsh;
    /** 展示含义：宠物主人用户 ID。数据来源：{@code entity.getOwner_id_wsh()}（:135）。计算/格式化：否。
     * null 可能性：可为 null（历史订单）；前端未消费。 */
    @Schema(description = "宠物主人用户ID")
    private Long owner_user_id_wsh;
    /** 展示含义：看护者用户 ID。数据来源：{@code access.keeperUserId()}（:136,728-730）。计算/格式化：否。
     * null 可能性：可为 null（keeper 记录不存在，:729）；前端未消费。 */
    @Schema(description = "看护者用户ID")
    private Long keeper_user_id_wsh;
    /** 展示含义：商户用户 ID。数据来源：{@code access.merchantUserId()}（:137,732-734）。计算/格式化：否。
     * null 可能性：可为 null（门店已删，:733）；前端未消费。 */
    @Schema(description = "商户用户ID")
    private Long merchant_user_id_wsh;
    /**
     * 展示含义：护理记录时间线，按时间倒序展示服务过程。
     * 数据来源：{@code listTimeline(...)} → {@code CareRecordDTO::from}（:138-140），按 record_time/created_at 倒序（:154-160）。
     * 计算/格式化：是，倒序投影。null 可能性：非 null 列表，但可为空集合；前端未消费。
     */
    @Schema(description = "时间线记录列表")
    private List<CareRecordDTO> timeline_wsh;
    /**
     * 展示含义：每日日报上传状态（哪些天已传/缺失）。
     * 数据来源：{@code getDailyUploadStatus}（:141,174-199），产出 requiredDays/missingDays 的 ISO 日期串。
     * 计算/格式化：是，服务端计算。null 可能性：非 null；前端未消费。
     */
    @Schema(description = "每日状态")
    private DailyStatusDTO daily_status_wsh;
}
