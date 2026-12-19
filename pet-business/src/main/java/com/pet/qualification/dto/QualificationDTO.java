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
    @Schema(description = "资质ID")
    private Long id_wsh;
    @Schema(description = "所有者类型")
    private String owner_type_wsh;
    @Schema(description = "所有者ID")
    private Long owner_id_wsh;
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    @Schema(description = "资质类型")
    private String qual_type_wsh;
    @Schema(description = "资质标题")
    private String title_wsh;
    @Schema(description = "资质文件URL")
    private String file_url_wsh;
    @Schema(description = "资质摘要")
    private String summary_wsh;
    @Schema(description = "审核状态")
    private String status_wsh;
    @Schema(description = "可见范围")
    private String visibility_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
