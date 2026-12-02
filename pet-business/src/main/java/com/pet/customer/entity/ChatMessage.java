package com.pet.customer.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 聊天消息实体，映射 {@code chat_message_wsh} 表，记录用户之间或用户与商家/看护者之间的即时通讯消息。
 * <p>支持文本、图片、视频、文件四种消息类型，包含已读未读标记和关联订单维度。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 发送/接收方、已读标记、时间戳与逻辑删除标志由服务端按会话上下文维护。
 */
@Getter
@Setter
@TableName("chat_message_wsh")
@Schema(description = "聊天消息实体")
public class ChatMessage {

    /**
     * 消息ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 发送方用户ID，决定消息归属。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人发送。
     */
    @TableField(value = "from_user_id_wsh")
    @Schema(description = "发送方用户ID")
    private Long from_user_id_wsh;

    /**
     * 接收方用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按会话上下文写入；客户端不应直接指定。
     */
    @TableField(value = "to_user_id_wsh")
    @Schema(description = "接收方用户ID")
    private Long to_user_id_wsh;

    /**
     * 关联订单ID，用于把聊天归入具体服务订单（可为空表示非订单会话）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按会话上下文写入；客户端不应直接指定。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 消息正文。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：客户端提交后由服务端落库；落库后不应由客户端随意改写。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 消息类型：text（文本）/ image（图片）/ video（视频）/ file（文件），来源：DDL 列注释，默认 text。
     * 约束类型：HARD（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端按消息内容判定写入；客户端提交的值不应绕过服务端判定。
     */
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 附件 URL，用于图片/视频/文件消息。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：服务端文件上传后写入；客户端不应直接填写任意外部地址。
     */
    @TableField(value = "file_url_wsh")
    @Schema(description = "文件URL")
    private String file_url_wsh;

    /**
     * 是否已读：0=未读、1=已读（来源：StatusCode.NOTIFICATION_UNREAD / NOTIFICATION_READ，04-status.md §14）。
     * 约束类型：HARD（DB tinyint NOT NULL，默认 0，无 CHECK）。
     * 数据来源：接收方读取时由服务端置位；客户端不应直接改写他人消息的已读状态。
     */
    @TableField(value = "`read_wsh`")
    @Schema(description = "是否已读")
    private Integer read_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除（来源：StatusCode.DELETE_*）。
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
