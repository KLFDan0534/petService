package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 服务产品图片展示 DTO（包含按服务端可信来源推导的公开 URL）。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
@Schema(description = "服务产品图片展示")
public class ServiceMediaDTO {

    /**
     * 用途：媒体行ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）。
     */
    @Schema(description = "媒体行ID")
    private Long id_wsh;

    /**
     * 用途：文件记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）。
     */
    @Schema(description = "文件记录ID")
    private Long file_id_wsh;

    /**
     * 用途：排序序号。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）。
     */
    @Schema(description = "排序序号")
    private Integer sort_order_wsh;

    /**
     * 用途：是否封面: 0-否 1-是。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）。
     */
    @Schema(description = "是否封面: 0-否 1-是")
    private Integer is_cover_wsh;

    /**
     * 用途：MinIO 对象名实时拼接，不接受客户端 URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）。
     */
    @Schema(description = "公开访问URL(服务端可信来源推导)")
    private String url_wsh;

    /**
     * 用途：原始文件名。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）。
     */
    @Schema(description = "原始文件名")
    private String original_name_wsh;

    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceMediaServiceImpl.java:215-224（url 按 file record 实时推导）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}