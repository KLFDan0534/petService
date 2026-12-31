package com.pet.customer.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 工单与投诉留言共用 {@code ticket_message_wsh}，按售后记录内部主键关联。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 消息归属、已读标记与时间戳由服务端按工单上下文维护。
 */
@Getter
@Setter
@TableName("ticket_message_wsh")
@Schema(description = "工单与投诉留言")
public class TicketMessage {

    @TableField("legacy_complaint_message_id_wsh")
    private Long legacy_complaint_message_id_wsh;

    @TableField("to_user_id_wsh")
    private Long to_user_id_wsh;


    /**
     * 消息ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 所属工单ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前工单写入；客户端不应指定其他工单的消息。
     */
    @TableField(value = "ticket_id_wsh")
    @Schema(description = "售后记录内部主键")
    private Long ticket_id_wsh;

    /**
     * 发言用户ID。
     * 历史投诉留言可能缺少发送人。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人发言。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 留言正文。
     * 仅有附件时正文可以为空。
     * 数据来源：客户端提交后由服务端落库；落库后不应随意改写。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 图片附件 URL。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：服务端文件上传后写入；客户端不应直接填写任意外部地址。
     */
    @TableField(value = "file_url_wsh")
    @Schema(description = "图片附件URL")
    private String file_url_wsh;

    /**
     * 是否已读：0=未读、1=已读（来源：StatusCode.NOTIFICATION_UNREAD / NOTIFICATION_READ，04-status.md §14）。
     * 约束类型：HARD（DB tinyint NOT NULL，默认 0，无 CHECK）。
     * 数据来源：接收方读取时由服务端置位；客户端不应直接改写。
     */
    @TableField(value = "is_read_wsh")
    @Schema(description = "是否已读")
    private Integer is_read_wsh;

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
