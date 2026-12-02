package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 文件记录响应，URL 由服务端按 object_name 生成。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class FileRecordDTO {
    /**
     * 用途：文件记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService。
     */
    @Schema(description = "文件记录ID")
    private Long id_wsh;
    /**
     * 用途：服务端按 object_name 生成。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService。
     */
    @Schema(description = "文件访问URL")
    private String url_wsh;
    /**
     * 用途：文件原始名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService。
     */
    @Schema(description = "文件原始名称")
    private String original_name_wsh;
    /**
     * 用途：文件类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService。
     */
    @Schema(description = "文件类型")
    private String file_type_wsh;
    /**
     * 用途：文件大小（字节）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService。
     */
    @Schema(description = "文件大小（字节）")
    private Long file_size_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FileRecordServiceImpl.java + MinIoService。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
