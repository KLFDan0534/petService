package com.pet.operation.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户通知实体，映射 {@code notification_wsh} 表，每个通知归属于单个用户。
 * <p>
 * 通知可由系统公告推送、订单状态变更等事件触发创建，
 * 创建后通过 SSE {@link NotificationBroadcaster} 实时推送给用户。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 通知内容与已读标记由服务端推送/读取流程写入，客户端不应伪造通知。
 */
@Getter
@Setter
@TableName("notification_wsh")
@Schema(description = "通知实体")
public class Notification {

    /**
     * 通知ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 接收通知的用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按事件触发上下文写入；客户端不应指定给他人发送通知。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    @TableField(value = "sender_id_wsh")
    @Schema(description = "通知触发者用户ID（如发消息的照护师/商家、转人工的用户；无明确触发者时为空）")
    private Long sender_id_wsh;

    /**
     * 通知标题。
     * 约束类型：HARD（DB varchar(200) NOT NULL，无默认值）。
     * 数据来源：服务端按事件模板生成；客户端不应直接指定。
     */
    @TableField(value = "title_wsh")
    @Schema(description = "标题")
    private String title_wsh;

    /**
     * 通知正文。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端按事件模板生成。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 通知类型，决定 related_id_wsh 指向哪张业务表，也决定前端点击通知后的跳转目标。
     * 当前写入值：order（订单状态）、order_fulfillment（订单聊天消息）、care_record（照护动态）、
     * order_feedback（订单评价提醒）、order_paid（新订单已支付）、refund（商家退款处理）、
     * refund_result（用户退款结果）、refund_admin（退款审核）、settlement（结算到账）、
     * wallet（钱包变动）、coupon（优惠券）、membership（会员）、notice（公告）、
     * complaint（投诉）、ticket（工单）、chat（AI转人工）、service_comment（服务评价）、
     * review（审核结果）、report（举报处理结果）、report_admin（举报待审核）、
     * ai_report（寄养总结报告）、system（平台异常提醒）。
     * 约束类型：SOFT（DB varchar(30)，可空，无 CHECK，未知值原样入库）。
     * 数据来源：服务端按事件类型写入；客户端不应直接指定。
     */
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 是否已读：0=未读、1=已读（来源：StatusCode.NOTIFICATION_UNREAD / NOTIFICATION_READ，04-status.md §14）。
     * 约束类型：HARD（DB tinyint NOT NULL，默认 0，无 CHECK）。
     * 数据来源：用户读取时由服务端置位；客户端不应直接改写。
     */
    @TableField(value = "is_read_wsh")
    @Schema(description = "是否已读")
    private Integer is_read_wsh;

    /**
     * 关联业务ID（多态关联，具体含义由 type_wsh 决定，没有独立的 related_type 字段）：
     * <ul>
     *   <li>order / order_fulfillment / order_feedback / order_paid / care_record /
     *       settlement / service_comment：订单ID</li>
     *   <li>refund：退款单ID（商家退款处理通知）</li>
     *   <li>refund_result：退款单ID（完整退款流程）或订单ID（订单直接退款）</li>
     *   <li>refund_admin：退款单ID；report / report_admin：内容审核记录ID</li>
     *   <li>notice：公告ID（NoticeServiceImpl），公告下架/删除后
     *       服务端按该字段级联下线或清理对应通知（见 NotificationServiceImpl）</li>
     *   <li>complaint：投诉ID（ComplaintServiceImpl 等）；ticket：工单ID（TicketServiceImpl）</li>
     *   <li>chat：发起转人工的用户ID；ai_report：宠物ID</li>
     *   <li>review：审核对象ID（商家/看护者/资质/客服申请/用户ID，视审核来源而定）</li>
     *   <li>wallet / coupon / membership / system：关联业务ID或为空</li>
     * </ul>
     * 解析时必须先看 type_wsh 再决定该 ID 指向哪张表；
     * 无关联业务的通知该字段为 NULL。
     * 前端/移动端点击通知时按 type_wsh + related_id_wsh 跳转对应详情页。
     * <p>约束类型：SOFT（DB bigint，可空，无 CHECK）。数据来源：服务端按 type_wsh 写入；客户端不应直接指定。</p>
     */
    @TableField(value = "related_id_wsh")
    @Schema(description = "关联业务ID（多态关联，含义由 type_wsh 决定：order/order_fulfillment/order_feedback/order_paid/care_record/settlement/service_comment=订单ID，refund=退款单ID，refund_result=退款单ID或订单ID，refund_admin=退款单ID，notice=公告ID，complaint=投诉ID，ticket=工单ID，chat=用户ID，ai_report=宠物ID，report/report_admin=审核记录ID；无关联业务时为空）")
    private Long related_id_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
