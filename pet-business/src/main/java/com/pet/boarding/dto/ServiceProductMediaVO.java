package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 服务产品公开详情中的单张图片（面向用户端服务详情页）。
 * <p>
 * 展示用途：详情页轮播/封面中的一张可信图片。URL 只允许来自服务端可信来源
 * （MinIO 受管对象或解析到内部文件记录的历史值），外部 /data/ 协议相对地址一律不下发
 * （{@code ServiceItemServiceImpl#resolvePublicMedia}，pet-business/.../boarding/service/impl/ServiceItemServiceImpl.java:733-754）。
 * 由服务端组装的只读响应，客户端传值不生效。
 */
@Data
public class ServiceProductMediaVO {
    /**
     * 展示含义：关联的文件记录 ID（用于回显/编辑定位）。
     * 数据来源：媒体行 {@code m.getFile_id_wsh()}（:737）；历史可信图回退分支未 set（:746-750）。
     * 计算/格式化：否。
     * null 可能性：历史回退分支为 null；前端 MerchantServices.vue:529 以 {@code ?? null} 兼容。
     */
    @Schema(description = "文件记录ID（历史兼容值无记录时为 null）")
    private Long file_id_wsh;
    /**
     * 展示含义：图片排序序号，前端据此排列。
     * 数据来源：媒体行 :738 / 回退时索引 i（:747）。
     * 计算/格式化：是（回退分支用索引派生）。null 可能性：非 null。
     */
    @Schema(description = "排序序号")
    private Integer sort_order_wsh;
    /**
     * 展示含义：是否为封面图。
     * 数据来源：媒体行 :739 / 回退时 {@code i==0?1:0}（:748）。
     * 计算/格式化：是（回退分支派生）。
     * null 可能性：非 null；状态映射：1=封面、0=非封面（非中文码），前端 ServiceDetail.vue:271 / localPhotos.js:74 以 {@code Number(...)===1} 判定。
     */
    @Schema(description = "是否封面（1=封面）")
    private Integer is_cover_wsh;
    /**
     * 展示含义：服务端可信图片 URL，前端直接渲染。
     * 数据来源：{@code m.getUrl_wsh()}（:740）/ {@code trusted.get(i)}（:749），来源经过可信过滤（:722-730）。
     * 计算/格式化：是，仅保留 MinIO 受管或内部文件记录解析值。
     * null 可能性：非 null（null 已被过滤）；前端 ServiceDetail.spec.js:158 验证拒绝外部地址。
     */
    @Schema(description = "服务端可信图片URL")
    private String url_wsh;
}
