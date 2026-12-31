package com.pet.geo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 高德地图配置响应对象。
 *
 * 用途：通过公开接口 {@code GET /api/geo/config} 向前端下发地图能力所需的密钥与距离半径配置。
 * 数据来源：均由 GeoController 从 Spring 配置（{@code gao.map.*} / 环境变量）读取后手动 set，客户端不参与。
 *
 * 注意：
 * 1. apiKey / jsApiKey / securityCode 为明文下发（公开接口无鉴权），属于既有设计取舍；
 *    前端可获取这些密钥，评估安全影响时需考虑高德控制台的域名/IP 白名单限制。
 * 2. enabled 由服务端根据 apiKey 是否为空计算得出，不直接来自配置。
 *
 * 本类为服务端组装的响应对象，不代表所有字段可由客户端修改。
 */
@Getter
@Setter
public class GeoConfigResponseDTO {
    /**
     * Web 服务 API 密钥（REST 接口用）。
     *
     * 用途：服务端调用高德 Web 服务 API（地理编码、距离计算等）的凭证。
     * 来源：配置 {@code gao.map.api-key}，兜底环境变量 {@code GAO_MAP_API_KEY}；
     *       null 时由 GeoController.trimToEmpty 转为空串（GeoController.java:48）。
     * 约束类型：AUTO（服务端注入，客户端传值被忽略）。
     * 注意：公开接口明文下发，且前端以本字段是否为空判定 enabled。
     */
    @Schema(description = "Web服务API密钥（REST接口用）")
    private String apiKey;

    /**
     * Web 端 JS API 密钥（地图 SDK 与定位插件用）。
     *
     * 用途：前端加载高德 JS SDK、调用定位插件的凭证。
     * 来源：配置 {@code gao.map.js-api-key}；为空时回退到 apiKey，
     *       兼容仅配置单一密钥的部署（GeoController.java:50-51）。
     * 约束类型：AUTO（服务端注入并计算回退，客户端传值被忽略）。
     * 注意：公开接口明文下发。
     */
    @Schema(description = "Web端(JS API)密钥（地图SDK与定位插件用）")
    private String jsApiKey;

    /**
     * 高德安全验证码（securityCode）。
     *
     * 用途：配合 JS API Key 使用，用于高德 SDK 的安全校验。
     * 来源：配置 {@code gao.map.security-code}，兜底环境变量 {@code GAO_MAP_SECURITY_CODE}；
     *       null 转空串。
     * 约束类型：AUTO（服务端注入，客户端传值被忽略）。
     * 注意：公开接口明文下发。
     */
    @Schema(description = "安全验证码")
    private String securityCode;

    /**
     * 宠物交接半径（米）。
     *
     * 用途：判断看护者与宠物主人是否到达可交接的地理范围。
     * 来源：配置 {@code gao.map.handover-radius-meters}，默认 500 米。
     * 约束类型：AUTO（服务端注入，客户端传值被忽略）。
     * 合法值：正整数米数；未配置时为 500。本字段为 int，空配置不会返回 null。
     */
    @Schema(description = "交接半径（米）")
    private int handoverRadiusMeters;

    /**
     * 看护者签到半径（米）。
     *
     * 用途：判断看护者签到位置是否在门店/服务点允许范围内。
     * 来源：配置 {@code gao.map.attendance-radius-meters}，兜底环境变量
     *       {@code GAO_MAP_ATTENDANCE_RADIUS_METERS}，默认 300 米
     *       （KeeperAttendanceServiceImpl.java:51,378 使用同一语义，非正数时回退 300）。
     * 约束类型：AUTO（服务端注入，客户端传值被忽略）。
     */
    @Schema(description = "签到半径（米）")
    private int attendanceRadiusMeters;

    /**
     * 地图能力是否启用。
     *
     * 用途：前端据此判断是否加载地图 SDK、展示地图相关功能。
     * 来源：服务端计算——{@code !apiKey.isEmpty()}（GeoController.java:56），非配置项。
     * 约束类型：AUTO（计算字段，客户端传值被忽略）。
     * 注意：仅依据 apiKey 是否为空，不检查 jsApiKey / securityCode。
     */
    @Schema(description = "是否启用")
    private boolean enabled;

    /**
     * 交接距离校验调试开关（是否已"取消定位判断"）。
     *
     * 用途：为 true 时表示服务端已关闭交接距离校验，前端据此统一取消所有定位调用，
     *       避免再触发浏览器定位权限弹窗与"定位失败"提示。
     * 来源：配置 {@code order.handover.allow-debug-skip}（与 OrderServiceImpl 校验开关同源）。
     */
    @Schema(description = "交接距离校验调试开关（true=已取消定位判断）")
    private boolean handoverDebugSkip;
}
