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
    /** 用途：宠物主人ID。来源：客户端 JSON 可传，但 Controller.java:204 用 token 用户ID覆盖。必填：AUTO（服务端赋值）。合法值：当前登录用户ID。约束：归属校验，客户端值被 OVERWRITTEN。非法处理：客户端传值被忽略（OVERWRITTEN）。 */
    @Schema(description = "主人ID")
    private Long owner_id_wsh;

    /** 用途：宠物名称。来源：客户端 JSON。必填：HARD（@NotBlank，@Valid 生效）。合法值：非空白字符串。约束：无长度注解、无 Service trim。非法处理：空→400。 */
    @Schema(description = "宠物名称")
    @NotBlank(message = "宠物名称不能为空")
    private String name_wsh;

    /** 用途：宠物类型。来源：客户端 JSON。必填：HARD（@NotBlank，@Valid 生效）。合法值：文档写 cat/dog/other，但无白名单（来源：PetServiceImpl.java:143）。约束：无枚举校验。非法处理：未知值原样入库（STORED）。 */
    @Schema(description = "宠物类型（cat/dog/other）")
    @NotBlank(message = "宠物类型不能为空")
    private String type_wsh;

    /** 用途：宠物品种。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：无。非法处理：原样入库（STORED）。 */
    @Schema(description = "品种")
    private String breed_wsh;

    /** 用途：宠物年龄（月）。来源：客户端 JSON（可选）。必填：非强制（@Positive 仅约束非 null 值）。合法值：>0。约束：null 允许入库。非法处理：≤0→@Valid 400。 */
    @Schema(description = "年龄（月）")
    @Positive(message = "年龄必须为正数")
    private Integer age_wsh;

    /** 用途：宠物体重（kg）。来源：客户端 JSON（可选）。必填：非强制（@Positive 仅约束非 null 值）。合法值：>0。约束：null 允许入库。非法处理：≤0→@Valid 400。 */
    @Schema(description = "体重（kg）")
    @Positive(message = "体重必须为正数")
    private BigDecimal weight_wsh;

    /** 用途：宠物性别。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：文档 0-未知/1-公/2-母，但无注解无 Service 校验。约束：无白名单。非法处理：任意整数入库（STORED）。 */
    @Schema(description = "性别（0-未知 1-公 2-母）")
    private Integer gender_wsh;
    /** 用途：是否已绝育。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：文档 0-否/1-是，无校验。约束：无白名单。非法处理：任意整数入库（STORED）。 */
    @Schema(description = "是否已绝育（0-否 1-是）")
    private Integer sterilized_wsh;
    /** 用途：是否已接种疫苗。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：文档 0-否/1-是，无校验。约束：无白名单。非法处理：任意整数入库（STORED）。 */
    @Schema(description = "是否已打疫苗（0-否 1-是）")
    private Integer vaccinated_wsh;
    /** 用途：宠物头像URL。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：无。非法处理：原样入库（STORED）。 */
    @Schema(description = "头像URL")
    private String avatar_wsh;
    /** 用途：宠物描述。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：无。非法处理：原样入库（STORED）。 */
    @Schema(description = "宠物描述")
    private String description_wsh;
    /** 用途：过敏信息。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：无。非法处理：原样入库（STORED）。 */
    @Schema(description = "过敏信息")
    private String allergies_wsh;
    /** 用途：生活习惯。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：无。非法处理：原样入库（STORED）。 */
    @Schema(description = "生活习惯")
    private String habits_wsh;
}
