package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 管理员钱包余额调整请求：POST /api/wallet/adjust，按 mode 分流为设置余额、入账或扣减。
 * 使用场景：管理端人工修正用户钱包；Controller 的 @RequestBody 未加 @Valid，DTO 注解（若有）不生效，是否生效取决于调用方 @Valid。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status，BeanUtils 全量拷贝不会覆盖这些服务端字段；
 * BusinessException(String) 默认 code=500，参数非法可能误报服务端错误；Wallet.@Version 乐观锁未装配 OptimisticLockerInnerInterceptor，实际未生效（X-10）。
 * 字段 @Schema 写 set/amount，但控制器实际只支持 set/add/subtract，见 getMode_wsh() 注释。
 */
@Getter
@Setter
public class WalletAdjustRequestDTO {
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    @Schema(description = "调整模式（set/amount）")
    private String mode_wsh = "set";
    @Schema(description = "设置余额（mode=set时使用）")
    private BigDecimal balance_wsh;
    @Schema(description = "调整金额（mode=amount时使用）")
    private BigDecimal amount_wsh;
    @Schema(description = "调整备注")
    private String remark_wsh;
    @Schema(description = "请求ID（幂等）")
    private String request_id_wsh;

    /**
     * 业务作用：返回管理员调整余额的模式标识，对空值与大小写做兜底处理。
     * 数据处理：mode_wsh 为 null 或空白时返回 "set"，否则 trim 后转小写。
     * 业务规则：默认模式为 set（直接设置余额）。
     * 注意事项：
     * 字段上的 @Schema 说明写的是 set/amount，而控制器实际分支用的是 set/add/subtract，文档与实现不一致；本 getter 为手写实现，Lombok @Getter 检测到同名方法后不再生成，实际以本方法为准。
     */
    public String getMode_wsh() {
        return mode_wsh == null || mode_wsh.isBlank() ? "set" : mode_wsh.trim().toLowerCase();
    }
}
