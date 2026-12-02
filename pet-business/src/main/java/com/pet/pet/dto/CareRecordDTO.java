package com.pet.pet.dto;

import com.pet.pet.entity.CareRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 护理记录数据传输对象
 * 使用场景：护理记录列表/详情与履约时间线返回；由实体通过 from() 静态映射，控制器与履约服务共用。
 * 注意：字段均由服务端实体填充，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Data
public class CareRecordDTO {
    /** 用途：护理记录主键。来源：内部组装（实体，from() 映射）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "护理记录ID")
    private Long id_wsh;
    /** 用途：关联订单ID。来源：内部组装（实体）。必填：不适用。合法值：订单主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /** 用途：关联宠物ID。来源：内部组装（实体）。必填：不适用。合法值：宠物主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;
    /** 用途：关联看护者ID。来源：内部组装（实体）。必填：不适用。合法值：看护者主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "养护人ID")
    private Long keeper_id_wsh;
    /** 用途：护理类型。来源：内部组装（实体）。必填：不适用。合法值：无白名单。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "护理类型")
    private String type_wsh;
    /** 用途：护理内容。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "护理内容")
    private String content_wsh;
    /** 用途：护理图片列表（JSON 数组字符串）。来源：内部组装（实体）。必填：不适用。合法值：JSON 数组字符串或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "图片列表（JSON数组）")
    private String images_wsh;
    /** 用途：护理发生时间。来源：内部组装（实体）。必填：不适用。合法值：服务端/客户端提交的发生时间。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "护理时间")
    private LocalDateTime record_time_wsh;
    /** 用途：记录创建时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /** 实体转 DTO：控制器与履约服务共用这一份映射，避免两处各写一遍。 */
    public static CareRecordDTO from(CareRecord entity) {
        CareRecordDTO dto = new CareRecordDTO();
        dto.setId_wsh(entity.getId_wsh());
        dto.setOrder_id_wsh(entity.getOrder_id_wsh());
        dto.setPet_id_wsh(entity.getPet_id_wsh());
        dto.setKeeper_id_wsh(entity.getKeeper_id_wsh());
        dto.setType_wsh(entity.getType_wsh());
        dto.setContent_wsh(entity.getContent_wsh());
        dto.setImages_wsh(entity.getImages_wsh());
        dto.setRecord_time_wsh(entity.getRecord_time_wsh());
        dto.setCreated_at_wsh(entity.getCreated_at_wsh());
        return dto;
    }
}
