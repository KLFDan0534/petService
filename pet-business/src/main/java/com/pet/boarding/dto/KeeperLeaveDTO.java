package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 看护者请假记录响应，审批状态由服务端审核流固定。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Getter
@Setter
public class KeeperLeaveDTO {
    /**
     * 用途：请假记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "请假记录ID")
    private Long id_wsh;
    /**
     * 用途：看护者ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "看护者ID")
    private Long keeper_id_wsh;
    /**
     * 用途：商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：看护者名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "看护者名称")
    private String keeper_name_wsh;
    /**
     * 用途：商家名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "商家名称")
    private String merchant_name_wsh;
    /**
     * 用途：开始日期。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "开始日期")
    private LocalDate start_date_wsh;
    /**
     * 用途：结束日期。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "结束日期")
    private LocalDate end_date_wsh;
    /**
     * 用途：请假原因。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "请假原因")
    private String reason_wsh;
    /**
     * 用途：审批状态 pending/approved/rejected。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "审批状态 pending/approved/rejected")
    private String status_wsh;
    /**
     * 用途：创建人。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "创建人")
    private Long created_by_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：更新时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:372-383（status 由服务端审核流固定）。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
