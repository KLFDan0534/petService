package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员切换看护者在线/离线/忙碌状态请求；注意本类状态字段与实体类型不一致。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>类型不一致风险：本类 status_wsh 为 String，而实体 Keeper.status_wsh 为 Integer；KeeperController.java:577 以 Integer.parseInt(statusStr) 转换且未捕获异常，非数字串（如 "abc"）抛 NumberFormatException 并经兜底映射为 HTTP 500。
 */
@Getter
@Setter
public class KeeperOnlineStatusRequestDTO {
    /**
     * 用途：在线状态：active/online/1、offline/3、busy/4。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：active|online|1|offline|3|busy|4 及可解析整数；Service 仅接受 ACTIVE/OFFLINE/BUSY 三态。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/controller/KeeperController.java:560-580 + pb:boarding/service/impl/KeeperS...
     * 非法处理：未知非数字串 → Integer.parseInt 抛 NumberFormatException → 500（E3）；合法但不可切换态 → BusinessException（:396-404）（拒绝）；注意 BusinessException(String) 默认 code=500，属错误码误报。
     * 来源：pb:boarding/controller/KeeperController.java:560-580 + pb:boarding/service/impl/KeeperS...。
     * 状态语义三方分裂：DB 注释（schema.sql:116）为 0=offline / 1=online，与 StatusCode 枚举 0=待审核、1=通过可接单、2=拒绝、3=离线、4=忙碌、5=辞职、6=被终止 冲突；前端 KeeperReviewStatus={0,1,2} 与 KeeperOnlineStatus={1,3,4} 合并后缺 5/6，AdminKeepers.vue 把 3/4/5/6 均显示为“已通过”。
     */
    @Schema(description = "在线状态")
    private String status_wsh;
}
