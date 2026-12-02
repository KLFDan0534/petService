package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 智能下单「一轮对话」请求。
 * <p>
 * {@code session_id_wsh} 为空 = 首轮：服务端先在内存里跑完一整轮，
 * 全部成功后才建会话入库；因此「点开页面但没发消息」不会产生任何记录。
 * <p>
 * 前端在首轮之前就生成好会话ID并每轮带上，配合 {@code request_id_wsh} 做到：
 * 网络超时重发时既不会多建一个会话，也不会把同一句话记两遍。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO、不写会话状态；服务端私有 ObjectMapper
 * （AgentSessionStoreImpl 读写 state_json、ChromaService 解析向量结果）与 HTTP 请求绑定隔离，不适用于本请求体。
 */
@Data
public class AgentMessageRequestDTO {

    /**
     * 用途：前端预生成的会话ID，首轮可空（服务端兜底生成），续轮沿用。
     * 来源：客户端 JSON；必填性：SOFT，{@code @Size(max=64)} + {@code @Pattern}（调用方带 {@code @Valid}，注解生效）。
     * 合法值：{@code ^[A-Za-z0-9_-]*$}，最长 64；约束：格式与长度注解校验，空值由服务端生成。
     * 非法处理：格式非法 → 400（E1）；撞用他人会话ID → 转可读 400（会话ID不可用），不作为存在性探针。
     */
    @Size(max = 64, message = "会话ID过长")
    @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "会话ID格式不正确")
    @Schema(description = "会话ID；首轮由前端预先生成并沿用，为空时服务端兜底生成")
    private String session_id_wsh;

    /**
     * 用途：本轮请求唯一标识，用于超时重发的幂等去重。
     * 来源：客户端 JSON；必填性：SOFT，{@code @Size(max=64)}（调用方带 {@code @Valid}，注解生效）。
     * 合法值：长度 ≤64；约束：命中 {@code lastRequestId} 时直接回放上轮结果，不调模型、不写第二条消息。
     * 非法处理：超长 → 400；重复值 → 幂等回放（非错误）。
     */
    @Size(max = 64, message = "request_id 过长")
    @Schema(description = "本轮请求唯一标识（前端生成），用于超时重发的幂等去重")
    private String request_id_wsh;

    /**
     * 用途：用户本轮输入，是意图抽取的唯一文本来源。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Size(max=500)}（调用方带 {@code @Valid}，注解生效）。
     * 合法值：trim 后非空白且 ≤500 字符；约束：长度上限。
     * 非法处理：空/超长 → 400（E1）；鉴权/格式通过后原样送入 LLM 抽取。
     */
    @NotBlank(message = "消息内容不能为空")
    @Size(max = 500, message = "消息过长，请控制在 500 字符以内")
    @Schema(description = "用户这一轮说的话")
    private String content_wsh;

    /**
     * 用途：纬度，首轮建议传，后续轮次可省略。
     * 来源：客户端 JSON；必填性：SOFT，可空（无注解校验）；合法值：无范围校验（待确认合法区间）。
     * 约束：本轮带坐标则覆盖状态坐标，否则沿用 state 中首轮坐标；非法处理：无校验，原样写入会话状态。
     */
    @Schema(description = "纬度（可空，首轮建议传；后续轮次可省略，服务端沿用）")
    private Double latitude_wsh;

    /**
     * 用途：经度，规则同纬度。
     * 来源：客户端 JSON；必填性：SOFT，可空（无注解校验）；合法值：无范围校验（待确认合法区间）。
     * 约束：需与纬度同时存在才覆盖；非法处理：无校验，原样写入会话状态。
     */
    @Schema(description = "经度（可空）")
    private Double longitude_wsh;

    /**
     * 用途：定位地址，仅展示。
     * 来源：客户端 JSON；必填性：SOFT，{@code @Size(max=200)}（调用方带 {@code @Valid}，注解生效）。
     * 合法值：长度 ≤200；约束：长度注解校验；非法处理：超长 → 400。
     */
    @Size(max = 200, message = "地址过长")
    @Schema(description = "定位地址（可空，仅展示）")
    private String address_wsh;
}
