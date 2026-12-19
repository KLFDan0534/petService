package com.pet.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 智能客服聊天记录实体，映射 {@code ai_chat_history_wsh} 表。
 * <p>按用户+会话分组持久化每次问答，前端可加载历史对话。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 记录 ID、用户归属、会话 ID、时间戳与逻辑删除标志均由服务端维护。
 */
@Getter
@Setter
@TableName("ai_chat_history_wsh")
@Schema(description = "AI 聊天记录实体")
public class AiChatHistory {

    /**
     * 聊天记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "记录ID")
    private Long id_wsh;

    /**
     * 发言用户ID，决定该条消息归属。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应直接指定。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 会话ID（UUID），与 {@code agent_session_wsh.session_id_wsh} 同值，用于把问答归入同一会话。
     * 约束类型：HARD（DB varchar(64) NOT NULL，无默认值）。
     * 数据来源：服务端生成（对话首轮创建会话时分配）；客户端不应直接指定。
     */
    @TableField(value = "session_id_wsh")
    @Schema(description = "会话ID (UUID)")
    private String session_id_wsh;

    /**
     * 消息角色：user（用户提问）/ assistant（AI 回答）。
     * 约束类型：HARD（DB varchar(20) NOT NULL，默认值由 DDL 决定为 text，无 CHECK）。
     * 数据来源：服务端按消息来源写入；客户端不应直接指定。
     */
    @TableField(value = "role_wsh")
    @Schema(description = "角色: user / assistant")
    private String role_wsh;

    /**
     * 消息正文。
     * 约束类型：HARD（DB text NOT NULL，无默认值，超长报 1406）。
     * 数据来源：服务端接收用户输入或 AI 输出后写入；客户端提交的是待落库内容，落库后不应被客户端随意改写。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "消息内容")
    private String content_wsh;

    /**
     * 本次回答参考的文档标题，多个以逗号分隔。
     * 约束类型：SOFT（DB varchar(500)，可空，无 CHECK，未知值原样入库）。
     * 数据来源：服务端检索知识库后写入；客户端不应直接指定。
     */
    @TableField(value = "sources_wsh")
    @Schema(description = "参考文档标题，逗号分隔")
    private String sources_wsh;

    /**
     * 是否需要转人工标记。
     * 约束类型：HARD（DB tinyint NOT NULL，默认 0；来源：StatusCode/DDL 的 0=否、1=是）。
     * 数据来源：服务端判定写入；客户端不应直接指定。
     */
    @TableField(value = "need_human_wsh")
    @Schema(description = "是否需要转人工")
    private Boolean need_human_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可直接修改。
     */
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除")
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
