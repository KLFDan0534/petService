package com.pet.common;

import java.util.Map;
import java.util.Set;

/**
 * 【订单状态常量定义】
 *
 * 业务作用：
 * 定义寄养订单的完整生命周期状态机常量。
 * 所有模块统一引用此类的常量，避免硬编码字符串。
 *
 * 状态流转：
 *
 * pending（待付款）
 *   ↓ 用户付款
 * paid（已付款）
 *   ├→ confirmed（商家/看护者接单）
 *   └→ cancelled（商家拒单或超时取消）
 * confirmed（已接单，等待看护者接收宠物）
 *   ↓ 看护者输入主人提供的 4 位交接码
 * received（已接收）
 *   ↓ 看护者上传开始服务照片
 * in_progress（服务中）
 *   ↓ 看护者完成服务
 * completed（已完成）
 *
 * 退款分支（从 paid 及之后状态可发起）：
 * 任意状态 → refunding → refunded
 *
 * 注意事项：
 * - pending 状态的订单超时未支付将自动取消
 * - paid 状态且超时未接单将自动确认（autoAccept）
 * - 完成时触发 AI 报告生成和商家结算
 * - 主人不需要手动标记"已送达"，接收由看护者凭交接码确认
 */
public final class OrderStatus {
    /**
     * 业务作用：阻止实例化，保证该类只作为状态常量容器使用。
     * 业务规则：常量类不允许创建实例。
     * 注意事项：新增状态需同步状态机流转与统计口径。
     */
    private OrderStatus() {}
    /**
     * 值：pending。业务含义：待付款，订单初始状态（OrderServiceImpl.java:524 创建时置入）。
     * 触发角色：用户；前置状态：无；后继状态：paid / cancelled。
     * DB 存储：pet_order_wsh.status_wsh VARCHAR(20) DEFAULT 'pending'；全项目无 CHECK 约束，
     * 非法值可入库，合法性依赖 Java 层常量白名单与前置态判断。
     */
    public static final String PENDING = "pending";
    /**
     * 值：paid。业务含义：已付款，支付成功后由支付系统推进。
     * 触发角色：支付系统（PaymentServiceImpl.java:320-328 CAS WHERE status=pending）；
     * 前置状态：pending；后继状态：confirmed / cancelled / refunding。
     */
    public static final String PAID = "paid";
    /**
     * 值：confirmed。业务含义：已接单，等待看护者凭交接码接收宠物。
     * 触发角色：商家 / 看护者 / 系统自动确认（抢单、指派、autoAccept）；
     * 前置状态：paid；后继状态：received / cancelled。改派时保持 confirmed 不变（OrderServiceImpl.java:929-932）。
     */
    public static final String CONFIRMED = "confirmed";
    /**
     * 值：received。业务含义：已接收，看护者输入主人提供的 4 位交接码后确认收到宠物。
     * 触发角色：看护者（OrderServiceImpl.java:1290-1315 CAS WHERE status=confirmed）；
     * 前置状态：confirmed；后继状态：in_progress。
     * 前端注意：管理端筛选 tab（AdminOrders.vue:190-196）缺 received 入口，需从"全部订单"进入查看。
     */
    public static final String RECEIVED = "received";
    /**
     * 值：in_progress。业务含义：服务中，看护者上传开始服务照片后进入。
     * 触发角色：看护者（OrderServiceImpl.java:1394-1408 CAS WHERE status=received）；
     * 前置状态：received；后继状态：completed。本状态无手动后继，完成必须走 /orders/complete。
     */
    public static final String IN_PROGRESS = "in_progress";
    /**
     * 值：completed。业务含义：已完成（履约终态），完成时触发 AI 报告生成与商家结算。
     * 触发角色：看护者 / 系统（OrderServiceImpl.java:1471-1472、1597-1601 CAS WHERE status=in_progress）；
     * 前置状态：in_progress；后继状态：终态。
     * 历史遗留：delivered 仅为历史注释中的废弃状态，Java 全项目无该状态常量、代码中未使用；
     * DB 只保留 delivered_at_wsh 等时间戳快照字段（非状态值），不构成兼容风险。
     */
    public static final String COMPLETED = "completed";
    /**
     * 值：cancelled。业务含义：已取消（终态）。
     * 触发角色：用户 / 商家 / 系统超时（含无人可分配、负责人不可用、拒单）；
     * 前置状态：pending / paid；后继状态：终态。写入带前置态 if + CAS（OrderServiceImpl.java:702-711、1014-1094）。
     */
    public static final String CANCELLED = "cancelled";
    /**
     * 值：refunding。业务含义：退款中，用户发起退款申请并进入审核/财务流程。
     * 触发角色：用户发起（白名单 REFUNDABLE_ORDER_STATUSES=Set.of(PAID, CONFIRMED)，RefundServiceImpl.java:53-55）；
     * 前置状态：paid / confirmed；后继状态：refunded，或审核驳回后回退至 paid / confirmed。
     * 前端注意：管理端筛选 tab（AdminOrders.vue:190-196）缺 refunding 入口。
     */
    public static final String REFUNDING = "refunding";
    /**
     * 值：refunded。业务含义：已退款（终态），退款审核通过后由财务完成资金退回。
     * 触发角色：审核通过 + 财务处理（RefundServiceImpl.java:318-321 CAS WHERE status=refunding）；
     * 前置状态：refunding；后继状态：终态。
     * 前端注意：管理端筛选 tab（AdminOrders.vue:190-196）缺 refunded 入口。
     */
    public static final String REFUNDED = "refunded";

    /**
     * 管理员手动修正允许的状态转移。
     *
     * 业务规则：
     * 1. 只允许沿履约链向前推进一步，不允许跳步——跳过 received 会绕过交接码校验，
     *    跳过 in_progress 会绕过开始照片；
     * 2. 不允许倒退；
     * 3. 不允许触碰资金态（paid/completed/cancelled/refunding/refunded），
     *    这些必须走支付、取消、完成、退款专用接口；
     * 4. in_progress 没有后继：完成订单必须走 /orders/complete。
     */
    public static final Map<String, Set<String>> MANUAL_TRANSITIONS = Map.of(
            CONFIRMED, Set.of(RECEIVED),
            RECEIVED, Set.of(IN_PROGRESS)
    );
}
