package com.pet.customer.dto;

import com.pet.common.PageRequestDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 【投诉列表查询参数】
 * <p>在通用分页参数基础上扩展筛选条件：状态、商家、关键字。</p>
 * <p>调用场景：管理员/商家/客服查看投诉列表时按条件筛选。</p>
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class ComplaintListRequestDTO extends PageRequestDTO {

    /**
     * 用途：pending/processing/resolved/rejected。
     * 输入来源：客户端 query 参数绑定（GET）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无白名单，直接作查询条件。
     * 约束：白名单：见合法值。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:196-205
     * 非法处理：未知值仅导致空结果。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:196-205。
     */
    @Schema(description = "投诉状态: pending/processing/resolved/rejected")
    private String status_wsh;

    /**
     * 用途：所属商家ID。
     * 输入来源：客户端 query 参数绑定（GET）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:196-205
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:196-205。
     */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;

    /**
     * 用途：标题/内容模糊匹配。
     * 输入来源：客户端 query 参数绑定（GET）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:196-205
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:196-205。
     */
    @Schema(description = "关键字，模糊匹配标题或内容")
    private String keyword;
}
