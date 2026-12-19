package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 宠物数据传输对象
 * 使用场景：宠物列表/详情响应；由 PetServiceImpl.toDTO 从实体逐字段组装并回填主人展示名。
 * 注意：字段均由服务端填充，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Data
public class PetDTO {
    @Schema(description = "宠物ID")
    private Long id_wsh;
    @Schema(description = "主人ID")
    private Long owner_id_wsh;
    @Schema(description = "宠物名称")
    private String name_wsh;
    @Schema(description = "宠物类型（cat/dog/other）")
    private String type_wsh;
    @Schema(description = "品种")
    private String breed_wsh;
    @Schema(description = "主人姓名")
    private String owner_name_wsh;
    @Schema(description = "年龄（月）")
    private Integer age_wsh;
    @Schema(description = "体重（kg）")
    private BigDecimal weight_wsh;
    @Schema(description = "性别（0-未知 1-公 2-母）")
    private Integer gender_wsh;
    @Schema(description = "是否已绝育（0-否 1-是）")
    private Integer sterilized_wsh;
    @Schema(description = "是否已打疫苗（0-否 1-是）")
    private Integer vaccinated_wsh;
    @Schema(description = "头像URL")
    private String avatar_wsh;
    @Schema(description = "宠物描述")
    private String description_wsh;
    @Schema(description = "过敏信息")
    private String allergies_wsh;
    @Schema(description = "生活习惯")
    private String habits_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
