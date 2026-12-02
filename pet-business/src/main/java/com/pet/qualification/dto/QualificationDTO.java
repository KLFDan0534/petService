package com.pet.qualification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资质记录响应，公开视图下 file_url_wsh 会被脱敏。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>status_wsh 合法值为 pending/approved/rejected（QualificationServiceImpl 私有常量，字面量与 ReviewStatus 相同但非同一常量类）；公开视图下 file_url_wsh 脱敏。
 */
@Data
public class QualificationDTO {
    /**
     * 用途：资质ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "资质ID")
    private Long id_wsh;
    /**
     * 用途：所有者类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "所有者类型")
    private String owner_type_wsh;
    /**
     * 用途：所有者ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "所有者ID")
    private Long owner_id_wsh;
    /**
     * 用途：用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：资质类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "资质类型")
    private String qual_type_wsh;
    /**
     * 用途：资质标题。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "资质标题")
    private String title_wsh;
    /**
     * 用途：资质文件URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "资质文件URL")
    private String file_url_wsh;
    /**
     * 用途：资质摘要。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "资质摘要")
    private String summary_wsh;
    /**
     * 用途：ReviewStatus.PENDING/APPROVED/REJECTED。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "审核状态")
    private String status_wsh;
    /**
     * 用途：VISIBILITY_MASKED_PUBLIC 等。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "可见范围")
    private String visibility_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：更新时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:qualification/service/impl/QualificationServiceImpl.java:242-254（publicView 时 file_u...。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
