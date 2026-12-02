package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 公告/Banner 详情响应。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>status_wsh 合法值依据 StatusCode：0=隐藏/草稿、1=显示/发布。
 */
@Data
public class NoticeDTO {
    /**
     * 用途：公告ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "公告ID")
    private Long id_wsh;
    /**
     * 用途：公告标题。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "公告标题")
    private String title_wsh;
    /**
     * 用途：公告内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "公告内容")
    private String content_wsh;
    /**
     * 用途：公告类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "公告类型")
    private String type_wsh;
    /**
     * 用途：投递方式。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "投递方式")
    private String delivery_type_wsh;
    /**
     * 用途：图片URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "图片URL")
    private String image_url_wsh;
    /**
     * 用途：链接URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "链接URL")
    private String link_url_wsh;
    /**
     * 用途：排序值。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
    /**
     * 用途：状态（0-草稿 1-发布）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "状态（0-草稿 1-发布）")
    private Integer status_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}