package com.pet.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * LLM 结构化提取结果（智能下单 plan 阶段）。
 * <p>由大模型将用户自然语言下单需求解析为结构化字段。</p>
 * <p>
 * 来源与约束：本类由服务端私有 ObjectMapper 解析 LLM 输出（AgentServiceImpl.java:878），
 * 与 HTTP 请求侧 Jackson 隔离——HTTP 未知字段为 IGNORED，而此处的未知字段会触发
 * {@code UnrecognizedPropertyException}，被 catch 后按解析失败降级（重试一次仍失败则返回 null → 静默降级为追问，本轮槽位丢失）。
 * 字段无 HTTP 校验注解；必填性由 Service 显式校验或按「null=本轮未提及」处理（沿用旧槽位，不表示清空）。
 */
@Data
public class AgentPromptResult {

    /**
     * 宠物昵称，找不到为 null。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：LOGICAL（Service 合并时仅接受非空值）；合法值：无白名单；
     * 约束：trim 后写入槽位；非法处理：本轮未提及 → null（沿用旧值），解析失败 → 降级追问、丢本轮槽位。
     */
    @JsonProperty("pet_name")
    private String petName;

    /**
     * 宠物类型/品种描述，找不到为 null。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：LOGICAL（仅接受非空值）；合法值：无白名单；
     * 约束：trim 后写入槽位；非法处理：本轮未提及 → null（沿用旧值），解析失败 → 降级追问、丢本轮槽位。
     */
    @JsonProperty("pet_type")
    private String petType;

    /**
     * 服务类型：BOARDING / GROOMING / TRAINING / WALK / MEDICAL；无法判断为 null。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：LOGICAL（SERVICE_TYPES 白名单，LLM schema 校验）；
     * 合法值：BOARDING / GROOMING / TRAINING / WALK / MEDICAL（LLM 输出约定）；约束：白名单校验；
     * 非法处理：未知值 → LLM 修复重试，两次失败 → 状态 failed。
     */
    @JsonProperty("service_type")
    private String serviceType;

    /**
     * 开始日期 yyyy-MM-dd，推算不出为 null。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：LOGICAL（仅接受可解析值）；合法值：ISO 格式 {@code yyyy-MM-dd}；
     * 约束：服务端 {@code LocalDate.parse} 校验，非法返回 null；非法处理：格式错 → 视为未提及（null），不报错。
     */
    @JsonProperty("start_date")
    private String startDate;

    /**
     * 寄养夜数（正整数），未提及为 null。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：LOGICAL（正整数 ≤365）；合法值：正整数且 ≤365；
     * 约束：语法树先挡小数（避免 Jackson 把 3.5 截断成 3）；非法处理：非法 → 校验失败 → LLM 修复重试。
     */
    @JsonProperty("nights")
    private Integer nights;

    /**
     * 旧提示词兼容字段（寄养天数），不参与计价；服务端优先使用 nights / max_price_per_night。
     * 来源：LLM 输出（私有 ObjectMapper，幻觉出口）；必填性：SOFT；合法值：正整数；约束：仅当 nights 缺失时兜底映射为 nights；
     * 非法处理：既非 nights 也非 days → 无法成单；只给 days 时服务端会回填 nights，避免用户改天数静默无效。
     */
    @JsonProperty("days")
    private Integer days;

    /**
     * 用户偏好的门店名/商圈关键词，没有为 null。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：SOFT（仅接受非空值）；合法值：无白名单；
     * 约束：trim 后写入槽位；非法处理：本轮未提及 → null（沿用旧值）。
     */
    @JsonProperty("merchant_keyword")
    private String merchantKeyword;

    /**
     * 每夜价格上限（预算），未提及为 null。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：LOGICAL（≥0）；合法值：非负金额；
     * 约束：Service 显式校验；非法处理：负数 → 校验失败 → LLM 修复重试。
     */
    @JsonProperty("max_price_per_night")
    private BigDecimal maxPricePerNight;

    /**
     * 旧提示词兼容字段（每日价格上限），不参与计价；服务端优先使用 max_price_per_night。
     * 来源：LLM 输出（私有 ObjectMapper，幻觉出口）；必填性：SOFT；合法值：非负金额；
     * 约束：不参与计价；非法处理：不影响最终报价。
     */
    @JsonProperty("max_price_per_day")
    private BigDecimal maxPricePerDay;

    /**
     * 计费单位：night / session / hour，未明确为 null；服务端必须用 BookingUnit 校验，不接受静默默认值。
     * 来源：LLM 输出（私有 ObjectMapper）；必填性：LOGICAL（BookingUnit.normalize 校验）；
     * 合法值：night / session / hour，智能下单最终强制 {@code night}；约束：最终单位必须为 night；
     * 非法处理：非 night → 抛 NeedUserInputException（追问），不静默按 night 处理。
     */
    @JsonProperty("unit")
    private String unit;
}
