package com.pet.customer.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 投诉沟通消息实体，映射 {@code complaint_message_wsh} 表。
 * <p>用于用户与客服在处理投诉过程中的往来消息。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 发送/接收方、已读标记与时间戳由服务端按会话上下文维护。
 */
@Getter
@Setter
@TableName("complaint_message_wsh")
@Schema(description = "投诉沟通消息实体")
public class ComplaintMessage {

    /**
     * 消息ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 所属投诉ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前投诉写入；客户端不应指定其他投诉的消息。
     */
    @TableField(value = "complaint_id_wsh")
    @Schema(description = "投诉ID")
    private Long complaint_id_wsh;

    /**
     * 发送人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人发言。
     */
    @TableField(value = "from_user_id_wsh")
    @Schema(description = "发送人ID")
    private Long from_user_id_wsh;

    /**
     * 接收人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按会话上下文写入；客户端不应直接指定。
     */
    @TableField(value = "to_user_id_wsh")
    @Schema(description = "接收人ID")
    private Long to_user_id_wsh;

    /**
     * 消息正文。
     * 约束类型：HARD（DB text NOT NULL，无默认值，超长报 1406）。
     * 数据来源：客户端提交后由服务端落库；落库后不应随意改写。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "消息内容")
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
