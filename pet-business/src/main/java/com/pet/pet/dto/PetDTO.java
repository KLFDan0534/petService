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
    /** 用途：宠物主键。来源：内部组装（实体）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "宠物ID")
    private Long id_wsh;
    /** 用途：主人ID。来源：内部组装（实体）。必填：不适用。合法值：用户主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "主人ID")
    private Long owner_id_wsh;
    /** 用途：宠物名称。来源：内部组装（实体）。必填：不适用。合法值：非空字符串。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "宠物名称")
    private String name_wsh;
    /** 用途：宠物类型。来源：内部组装（实体）。必填：不适用。合法值：文档 cat/dog/other，实际无白名单。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "宠物类型（cat/dog/other）")
    private String type_wsh;
    /** 用途：宠物品种。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "品种")
    private String breed_wsh;
    /** 用途：主人展示名（昵称优先，缺失回退用户名）。来源：内部组装（User 查询）。必填：不适用。合法值：昵称/用户名或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "主人姓名")
    private String owner_name_wsh;
    /** 用途：宠物年龄（月）。来源：内部组装（实体）。必填：不适用。合法值：>0 或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "年龄（月）")
    private Integer age_wsh;
    /** 用途：宠物体重（kg）。来源：内部组装（实体）。必填：不适用。合法值：>0 或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "体重（kg）")
    private BigDecimal weight_wsh;
    /** 用途：宠物性别。来源：内部组装（实体）。必填：不适用。合法值：文档 0-未知/1-公/2-母，实际无校验。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "性别（0-未知 1-公 2-母）")
    private Integer gender_wsh;
    /** 用途：是否已绝育。来源：内部组装（实体）。必填：不适用。合法值：文档 0-否/1-是，实际无校验。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "是否已绝育（0-否 1-是）")
    private Integer sterilized_wsh;
    /** 用途：是否已接种疫苗。来源：内部组装（实体）。必填：不适用。合法值：文档 0-否/1-是，实际无校验。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "是否已打疫苗（0-否 1-是）")
    private Integer vaccinated_wsh;
    /** 用途：宠物头像URL。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "头像URL")
    private String avatar_wsh;
    /** 用途：宠物描述。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "宠物描述")
    private String description_wsh;
    /** 用途：过敏信息。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "过敏信息")
    private String allergies_wsh;
    /** 用途：生活习惯。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "生活习惯")
    private String habits_wsh;
    /** 用途：宠物档案创建时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
