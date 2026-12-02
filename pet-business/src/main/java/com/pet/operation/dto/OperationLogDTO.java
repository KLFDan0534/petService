package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 操作日志响应，由 AOP 切面记录操作人、模块、耗时与结果。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class OperationLogDTO {
    /**
     * 用途：操作日志ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "操作日志ID")
    private Long id_wsh;
    /**
     * 用途：操作用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "操作用户ID")
    private Long user_id_wsh;
    /**
     * 用途：操作用户名。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "操作用户名")
    private String username_wsh;
    /**
     * 用途：操作模块。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "操作模块")
    private String module_wsh;
    /**
     * 用途：操作类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "操作类型")
    private String operation_wsh;
    /**
     * 用途：操作描述。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "操作描述")
    private String description_wsh;
    /**
     * 用途：请求方法。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "请求方法")
    private String method_wsh;
    /**
     * 用途：请求URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "请求URL")
    private String request_url_wsh;
    /**
     * 用途：IP地址。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "IP地址")
    private String ip_address_wsh;
    /**
     * 用途：执行时长（毫秒）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "执行时长（毫秒）")
    private Long duration_wsh;
    /**
     * 用途：操作状态（0-失败 1-成功）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "操作状态（0-失败 1-成功）")
    private Integer status_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:admin/aspect/LogOperationAspect.java + pb:operation/service/impl/OperationLogService...。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}