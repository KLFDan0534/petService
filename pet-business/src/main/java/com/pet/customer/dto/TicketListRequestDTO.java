package com.pet.customer.dto;

import com.pet.common.PageRequestDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 工单和投诉共用的列表查询参数。
 * <p>在通用分页参数基础上扩展筛选条件：
 * 状态、分类、优先级、处理人、关键字（标题/内容模糊匹配）。</p>
 * <p>分类、优先级和处理人筛选仅适用于普通工单。</p>
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class TicketListRequestDTO extends PageRequestDTO {

    /** 合法值：无白名单，直接作查询条件。；非法处理：未知值 → 空结果。 */
    @Schema(description = "售后状态 pending/processing/resolved，普通工单另有 closed，投诉另有 rejected")
    private String status_wsh;

    /** 合法值：无白名单。；非法处理：未知值 → 空结果。 */
    @Schema(description = "普通工单分类，含旧版 complaint 分类")
    private String category_wsh;

    /** 合法值：无白名单。；非法处理：未知值 → 空结果。 */
    @Schema(description = "工单优先级: low/medium/high/urgent")
    private String priority_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "处理人用户ID，只看某人处理的工单")
    private Long assignee_id_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "关键字，模糊匹配标题或内容")
    private String keyword;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;
}
