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
    /** 合法值：active|online|1|offline|3|busy|4 及可解析整数；Service 仅接受 ACTIVE/OFFLINE/BUSY 三态。 */
    @Schema(description = "在线状态")
    private String status_wsh;
}
