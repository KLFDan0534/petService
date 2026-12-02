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
    /** 用途：被调整的用户ID。来源：客户端 JSON。必填：Service 校验（set 分支显式非空；add/subtract 分支无显式校验）。合法值：存在的用户ID。约束：仅 ADMIN 可调用；空值在 set 模式→400，其他模式可能 NPE→500。非法处理：拒绝/服务端错误。 */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /** 用途：余额调整模式，决定使用 balance_wsh 还是 amount_wsh。来源：客户端 JSON（可选，默认 "set"）。必填：无校验注解（端点无 @Valid）。合法值：set（直接设置）/add（入账）/subtract（扣减），来源：WalletController.java:143-161。约束：手写 getter 做 trim+小写，字段 @Schema 的 set/amount 与实现不一致。非法处理：其他值→400「不支持的调整方式」。 */
    @Schema(description = "调整模式（set/amount）")
    private String mode_wsh = "set";
    /** 用途：设置的目标余额（mode=set 时使用）。来源：客户端 JSON（可选）。必填：Service 校验（set 模式）。合法值：≥0 且不得小于当前冻结金额（来源：AccountingServiceImpl.setBalanceByAdmin）。约束：两位小数。非法处理：负数/低于冻结额→400。 */
    @Schema(description = "设置余额（mode=set时使用）")
    private BigDecimal balance_wsh;
    /** 用途：增减金额（mode=add/subtract 时使用）。来源：客户端 JSON（可选）。必填：Service 校验（add/subtract 模式）。合法值：>0（来源：AccountingServiceImpl.positive）。约束：两位小数。非法处理：空/≤0→400。 */
    @Schema(description = "调整金额（mode=amount时使用）")
    private BigDecimal amount_wsh;
    /** 用途：调整备注，写入流水描述。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束；空值被替换为默认描述。约束：无。非法处理：无校验，原样使用。 */
    @Schema(description = "调整备注")
    private String remark_wsh;
    /** 用途：幂等请求ID。来源：客户端 JSON（可选）。必填：无校验（SOFT）。合法值：非空字符串；空则生成 "admin-wallet:adminId:userId:nanoTime"。约束：含 nanoTime 的缺省键并非真正幂等（X-14）。非法处理：空值被覆盖。 */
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
