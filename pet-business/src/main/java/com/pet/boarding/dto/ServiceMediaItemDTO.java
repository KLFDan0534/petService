package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 服务产品图片条目（聚合替换请求内嵌项）。
 * <p>
 * 客户端只提交文件记录ID与排序/封面语义，绝不提交任意外部 URL。
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
@Schema(description = "服务产品图片条目")
public class ServiceMediaItemDTO {

    /** 合法值：文件存在且 purpose=product 且归属本商家。；非法处理：缺/非法 → 400/403（:108-120,155-156）（拒绝）。 */
    @Schema(description = "产品用途文件记录ID(file_record_wsh.id_wsh)")
    private Long file_id_wsh;

    /** 合法值：≥0 且连续唯一。；非法处理：非法 → 400（:164-178）（拒绝）。 */
    @Schema(description = "排序序号(0..N 连续唯一)")
    private Integer sort_order_wsh;

    /** 合法值：0/1，恰好一个封面。；非法处理：非法 → 400（:168-183）（拒绝）。 */
    @Schema(description = "是否封面: 0-否 1-是")
    private Integer is_cover_wsh;
}