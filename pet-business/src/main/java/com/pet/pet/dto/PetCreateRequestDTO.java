package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;

/**
 * 宠物创建请求：用户 POST /api/pets 添加自己的宠物。
 * 使用场景：用户端宠物档案新建；Controller 使用 @Valid @RequestBody（PetController.java:202），字段注解生效，并用 token 用户ID强制覆盖 owner_id_wsh。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status 等服务端自动字段；
 * Service 的 BusinessException("未指定宠物主人") 默认 code=500，但 HTTP 路径已被 token 覆盖，字段不可由客户端触发。
 */
@Data
public class PetCreateRequestDTO {
    @Schema(description = "主人ID")
    private Long owner_id_wsh;

    @Schema(description = "宠物名称")
    @NotBlank(message = "宠物名称不能为空")
    private String name_wsh;

    @Schema(description = "宠物类型（cat/dog/other）")
    @NotBlank(message = "宠物类型不能为空")
    private String type_wsh;

    @Schema(description = "品种")
    private String breed_wsh;

    @Schema(description = "年龄（月）")
    @Positive(message = "年龄必须为正数")
    private Integer age_wsh;

    @Schema(description = "体重（kg）")
    @Positive(message = "体重必须为正数")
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
}
