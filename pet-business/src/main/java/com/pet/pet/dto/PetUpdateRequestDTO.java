package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;

/**
 * 宠物档案更新请求：用户 PUT /api/pets/{id} 部分更新宠物信息。
 * 使用场景：宠物档案编辑；Controller 使用 @Valid @RequestBody（PetController.java:229），字段注解生效，但 @Positive 仅约束非 null 值。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status 等服务端自动字段；owner_id_wsh 不在 DTO 中，归属不可变更；null 表示不更新，无法清空字段；
 * Service 的 BusinessException(String) 默认 code=500（无权限/记录不存在等路径）。
 */
@Data
public class PetUpdateRequestDTO {
    /** 用途：宠物名称。来源：客户端 JSON（可选）。必填：无校验（无 @NotBlank）。合法值：无约束，空串可写入。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "宠物名称")
    private String name_wsh;
    /** 用途：宠物类型。来源：客户端 JSON（可选）。必填：非强制（SOFT+FREE）。合法值：文档 cat/dog/other，无白名单。约束：null→不更新。非法处理：未知值原样入库（STORED）。 */
    @Schema(description = "宠物类型（cat/dog/other）")
    private String type_wsh;
    /** 用途：宠物品种。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "品种")
    private String breed_wsh;

    /** 用途：宠物年龄（月）。来源：客户端 JSON（可选）。必填：非强制（@Positive 仅约束非 null 值）。合法值：>0。约束：null→不更新。非法处理：≤0→@Valid 400。 */
    @Schema(description = "年龄（月）")
    @Positive(message = "年龄必须为正数")
    private Integer age_wsh;

    /** 用途：宠物体重（kg）。来源：客户端 JSON（可选）。必填：非强制（@Positive 仅约束非 null 值）。合法值：>0。约束：null→不更新。非法处理：≤0→@Valid 400。 */
    @Schema(description = "体重（kg）")
    @Positive(message = "体重必须为正数")
    private BigDecimal weight_wsh;

    /** 用途：宠物性别。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：文档 0-未知/1-公/2-母，无校验。约束：null→不更新。非法处理：任意整数入库（STORED）。 */
    @Schema(description = "性别（0-未知 1-公 2-母）")
    private Integer gender_wsh;
    /** 用途：是否已绝育。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：文档 0-否/1-是，无校验。约束：null→不更新。非法处理：任意整数入库（STORED）。 */
    @Schema(description = "是否已绝育（0-否 1-是）")
    private Integer sterilized_wsh;
    /** 用途：是否已接种疫苗。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：文档 0-否/1-是，无校验。约束：null→不更新。非法处理：任意整数入库（STORED）。 */
    @Schema(description = "是否已打疫苗（0-否 1-是）")
    private Integer vaccinated_wsh;
    /** 用途：宠物头像URL。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "头像URL")
    private String avatar_wsh;
    /** 用途：宠物描述。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "宠物描述")
    private String description_wsh;
    /** 用途：过敏信息。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "过敏信息")
    private String allergies_wsh;
    /** 用途：生活习惯。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "生活习惯")
    private String habits_wsh;
}
