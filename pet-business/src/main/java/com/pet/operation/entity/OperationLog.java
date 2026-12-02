package com.pet.operation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 操作日志实体，映射 {@code operation_log_wsh} 表，记录管理员在后台的关键操作行为。
 * <p>
 * 包括操作模块、操作类型、请求详情（URL、参数、请求体、响应体）、
 * 操作人信息、IP 地址、执行耗时和状态，用于安全审计和问题追溯。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 日志由服务端切面/拦截器自动采集，客户端不应构造或改写审计记录。
 */
@Getter
@Setter
@TableName("operation_log_wsh")
@Schema(description = "操作日志实体")
public class OperationLog {

    /**
     * 日志ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 操作人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端从登录上下文写入；客户端不应指定他人。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 操作人用户名快照。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端从登录上下文写入；客户端不应指定。
     */
    @TableField(value = "username_wsh")
    @Schema(description = "用户名")
    private String username_wsh;

    /**
     * 操作所属业务模块。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端按请求路径/切面写入。
     */
    @TableField(value = "module_wsh")
    @Schema(description = "模块")
    private String module_wsh;

    /**
     * 操作类型（如新增、修改、删除）。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端按切面写入。
     */
    @TableField(value = "operation_wsh")
    @Schema(description = "操作")
    private String operation_wsh;

    /**
     * 操作描述。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：服务端按操作生成。
     */
    @TableField(value = "description_wsh")
    @Schema(description = "描述")
    private String description_wsh;

    /**
     * HTTP 请求方法。
     * 约束类型：SOFT（DB varchar(10)，可空，无 CHECK）。
     * 数据来源：服务端从请求对象写入。
     */
    @TableField(value = "method_wsh")
    @Schema(description = "请求方法")
    private String method_wsh;

    /**
     * HTTP 请求 URL。
     * 约束类型：SOFT（DB varchar(500)，可空，无 CHECK）。
     * 数据来源：服务端从请求对象写入。
     */
    @TableField(value = "request_url_wsh")
    @Schema(description = "请求URL")
    private String request_url_wsh;

    /**
     * 请求参数快照。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端从请求对象采集；可能含敏感信息，输出时需注意脱敏。
     */
    @TableField(value = "request_params_wsh")
    @Schema(description = "请求参数")
    private String request_params_wsh;

    /**
     * 请求体快照。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端从请求对象采集；可能含敏感信息，输出时需注意脱敏。
     */
    @TableField(value = "request_body_wsh")
    @Schema(description = "请求体")
    private String request_body_wsh;

    /**
     * 响应体快照。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端从响应对象采集；可能含敏感信息，输出时需注意脱敏。
     */
    @TableField(value = "response_body_wsh")
    @Schema(description = "响应体")
    private String response_body_wsh;

    /**
     * 操作来源 IP 地址。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端从请求上下文写入。
     */
    @TableField(value = "ip_address_wsh")
    @Schema(description = "IP地址")
    private String ip_address_wsh;

    /**
     * 操作耗时（毫秒）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端计时写入。
     */
    @TableField(value = "duration_wsh")
    @Schema(description = "耗时(ms)")
    private Long duration_wsh;

    /**
     * 操作结果状态：1=成功、0=失败，来源：StatusCode.LOG_SUCCESS / LOG_FAILURE（04-status.md §19）。
     * 约束类型：SOFT（DB 无 CHECK；04-status.md §19 记为无默认值，写入遗漏为 NULL 会使报表漏计）。
     * 数据来源：服务端按执行结果写入；客户端不应指定。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 失败时的错误信息。
     * 约束类型：FREE（DB varchar(2000)，无 CHECK，超长报 1406）。
     * 数据来源：服务端捕获异常时写入。
     */
    @TableField(value = "error_msg_wsh")
    @Schema(description = "错误信息")
    private String error_msg_wsh;

    /**
     * 创建时间，即操作发生时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
