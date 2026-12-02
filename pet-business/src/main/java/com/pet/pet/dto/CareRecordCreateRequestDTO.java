package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 护理记录创建请求：看护者/商家/管理员 POST /api/care-records 为指定订单新增护理记录。
 * 使用场景：护理时间线手工补录；Controller 使用 @Valid @RequestBody（CareRecordController.java:150），字段注解生效（本类无校验注解）。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status 等服务端自动字段；BusinessException(String) 默认 code=500（记录不存在等路径会误报服务端错误）。
 */
@Data
public class CareRecordCreateRequestDTO {
    /** 用途：关联订单ID，决定权限与默认宠物/看护者。来源：客户端 JSON。必填：Service 校验（无注解）。合法值：存在且有写权限的订单。约束：非管理员需为分配看护者/商家且在岗。非法处理：空→400；不存在→404；无权→403。 */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /** 用途：护理记录关联宠物ID。来源：客户端 JSON（可选）。必填：无校验（SOFT）。合法值：空则取订单 pet_id。约束：与订单宠物无一致性校验，客户端值优先，可挂到非本订单宠物（05-cross-mapping-a P2）。非法处理：原样入库（STORED）。 */
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;
    /** 用途：护理记录关联看护者ID。来源：客户端 JSON（可选）。必填：无校验（SOFT）。合法值：空则取订单 keeper_id。约束：与订单看护者无一致性校验，客户端值优先（05-cross-mapping-a P2）。非法处理：原样入库（STORED）。 */
    @Schema(description = "养护人ID")
    private Long keeper_id_wsh;
    /** 用途：护理类型（如 note 等）。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无白名单。约束：本分支不校验；履约分支空值默认 note。非法处理：任意值原样入库（STORED）。 */
    @Schema(description = "护理类型")
    private String type_wsh;
    /** 用途：护理内容文本。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束；本分支无服务端非空校验（履约分支要求与 images 不可同时为空）。非法处理：空串可入库（STORED）。 */
    @Schema(description = "护理内容")
    private String content_wsh;
    /** 用途：护理图片列表（JSON 数组字符串）。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：JSON 数组字符串；本分支不解析校验（履约分支必填校验）。非法处理：空可入库（STORED）。 */
    @Schema(description = "图片列表（JSON数组）")
    private String images_wsh;
    /** 用途：护理发生时间。来源：客户端 JSON（可选）。必填：非强制（AUTO 兜底）。合法值：空则取服务端 now()；本分支不校验是否落在服务期内（履约分支校验）。非法处理：客户端值原样使用。 */
    @Schema(description = "护理时间")
    private LocalDateTime record_time_wsh;
}
