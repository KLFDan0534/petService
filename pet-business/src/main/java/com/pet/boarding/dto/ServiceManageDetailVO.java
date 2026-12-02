package com.pet.boarding.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 服务产品管理详情（面向商家端 / 管理端服务管理页，如 MerchantServices.vue 的编辑回显）。
 * <p>
 * 展示用途：供管理端完整回显与再编辑单个服务：标量字段复用 {@link ServiceItemDTO}（含内部状态与原始图册），
 * 图册为原样的有序媒体条目（含 file_id 与封面标记）。由服务端组装的只读响应
 * （{@code ServiceItemServiceImpl#getManageDetail}，
 * pet-business/.../boarding/service/impl/ServiceItemServiceImpl.java:684-690），客户端传值不生效。
 * <p>与公开详情 {@link ServiceProductDetailVO} 不同，本类不脱敏、面向管理端。
 */
@Data
public class ServiceManageDetailVO {
    /**
     * 展示含义：服务标量信息（名称、价格、内部状态、原始图册等），用于管理端表单回显。
     * 数据来源：{@code toDTO(getById(id))}（ServiceItemServiceImpl.java:687），id 入参校验见 :685。
     * 计算/格式化：否，DTO 投影。
     * null 可能性：非 null（id 校验通过后）；前端 MerchantServices.vue:523 读 detail.service_wsh.price_wsh。
     */
    @Schema(description = "服务标量信息")
    private ServiceItemDTO service_wsh;
    /**
     * 展示含义：有序图册（含文件记录 ID 与封面标记），供管理端图片再编辑/排序。
     * 数据来源：{@code serviceMediaService.listMedia(id)}（:688）。
     * 计算/格式化：否，服务端按 sort_order 排列。
     * null 可能性：非 null，但可为空列表；前端 MerchantServices.vue:529 消费。
     */
    @Schema(description = "有序图册（含文件记录ID与封面标记）")
    private List<ServiceMediaDTO> media_wsh;
}
