package com.pet.ai.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 智能下单会话状态实体，映射 {@code agent_session_wsh} 表。
 * <p>
 * 一行 = 一个「已经说过话」的会话。结构化状态全部收在 {@code state_json_wsh}，
 * 对话消息仍存在 {@code ai_chat_history_wsh}（两者按同一个 session_id 关联）。
 * <p>
 * 空会话不入库：本表的插入只发生在首条消息处理成功之后。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 会话 ID、状态与时间字段均由服务端按业务规则生成或维护。
 */
@Getter
@Setter
@TableName("agent_session_wsh")
@Schema(description = "智能下单会话状态")
public class AgentSession {

    /**
     * 会话ID，与 {@code ai_chat_history_wsh.session_id_wsh} 同值，
     * 由 AiChatHistoryService.newSessionId() 生成（UUID 去横线 32 字符）。
     * 约束类型：AUTO（主键策略 INPUT 由应用生成，DB 为 varchar(64) NOT NULL 且唯一）。
     * 数据来源：服务端生成；客户端不应传入，重复时由数据库唯一约束兜底。
     */
    @TableId(value = "session_id_wsh", type = IdType.INPUT)
    @Schema(description = "会话ID")
    private String session_id_wsh;

    /**
     * 会话所属用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应直接指定，NULL 或类型不符会被数据库拒绝。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 首条用户输入截断，供历史会话列表直接展示，避免联查聊天表。
     * 约束类型：SOFT（DB varchar(200)，无 CHECK，未知值原样入库）。
     * 数据来源：服务端截取首条用户输入生成；客户端不应直接指定。
     */
    @TableField(value = "title_wsh")
    @Schema(description = "会话标题")
    private String title_wsh;

    /**
     * AgentSessionState 的 JSON 序列化结果。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端会话状态机序列化写入；客户端不应直接构造，避免污染会话状态。
     */
    @TableField(value = "state_json_wsh")
    @Schema(description = "结构化会话状态 JSON")
    private String state_json_wsh;

    /**
     * 会话状态：COLLECTING（信息收集中）/ AWAIT_CONFIRM（方案待确认）/ CONFIRMED（已确认下单）。
     * 来源：AgentServiceImpl 的 STATUS_COLLECTING / STATUS_AWAIT_CONFIRM / STATUS_CONFIRMED 常量，DB 默认 COLLECTING，
     * 与 state_json_wsh 内的 status 同步冗余，用于 CAS 防重复下单。
     * 约束类型：SOFT——写入路径把 state.getStatus() 直接落库，无值域白名单校验，数据库也无 CHECK；
     * 非法值可入库并使会话卡死（来源：04-status.md §21）。
     * 数据来源：服务端状态机写入；客户端不应直接传入。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "会话状态")
    private String status_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 最后活动时间。
     * 约束类型：AUTO——未标注 fill，由 Mapper 的 CAS UPDATE 显式写入，DB 默认 CURRENT_TIMESTAMP 但无 ON UPDATE。
     * 数据来源：服务端时间；客户端不应传入。
     */
    @TableField(value = "updated_at_wsh")
    @Schema(description = "最后活动时间")
    private LocalDateTime updated_at_wsh;
}
