package com.pet.common;

import java.util.List;

/**
 * 【全局统一状态码枚举】
 *
 * 定义位置：pet-common/src/main/java/com/pet/common/StatusCode.java。
 * 实现形式：enum（全项目仅 2 个 enum，另一个为 UserProfileAction），值写入实体 status 类字段。
 * DB 存储：按模块分别为 TINYINT / INT（user、merchant、keeper、service、notice、notification、delete
 * 为 TINYINT，operation_log 为 INT 且无默认值）；全项目数据库无 CHECK 约束，非法值可入库，
 * 合法性依赖 Java 层常量白名单、Service 前置态 if 与 CAS。
 * 合法状态全集（按模块）：用户 0/1；商家 0/1/2；看护者 0/1/2/3/4/5/6；服务 0/1；公告 0/1；
 * 操作日志 0/1；已读 0/1；删除标记 0/1。
 *
 * 业务作用：
 * 集中管理所有业务实体的状态整型值，避免各模块硬编码。
 * 不同模块同一整型值可能含义不同（如 0 在用户=禁用，在商户=待审核），
 * 因此不设计全局唯一状态值，而是按业务模块归类。
 *
 * 使用场景：
 * 实体 status 字段赋值、查询条件比较时引用，如：
 * {@code entity.setStatus(StatusCode.USER_ACTIVE.getValue())}
 *
 * 【复核后更正 · 已确认的风险与口径】
 * 1. 用户 status 无值域白名单为 P1（非 P0）：管理端 PUT /api/users/{id}/status 的 DTO 仅 @NotNull，
 *    UserServiceImpl.updateUser() 直接写库；登录只判断 ==0，写非 0 值（如 99）会绕过封禁语义，
 *    但该接口仅管理员可达（@PreAuthorize hasRole ADMIN），不构成提权。
 * 2. 看护者状态三方语义分裂（P1）：DB COMMENT（schema.sql:116）写 0=offline、1=online，
 *    与代码 0=待审核、1=审核通过、3=离线冲突（COMMENT 为过时历史遗留）；
 *    前端拆成 KeeperReviewStatus/KeeperOnlineStatus 仍缺 5（辞职）/6（终止）映射，
 *    AdminKeepers.vue 把 3/4/5/6 都显示为"已通过"。
 * 3. 跨状态域复核发现（本类不定义这些域，仅登记口径）：
 *    - AI 会话状态：字符串直写（state.getStatus() 无白名单即写库），大写 COLLECTING/AWAIT_CONFIRM/CONFIRMED
 *      与小写 await_confirm/collecting 双轨并存，新增/变更状态时前端 if 链静默落入默认分支（丢槽位）；
 *      外部 JSON/LLM 是否可污染该字符串：UNKNOWN（state_json 由服务端生成，外部可控性有限）。
 *    - 订单筛选 tab 缺 received/refunding/refunded 三值（AdminOrders.vue:190-196）。
 *    - 工单分类存在两套前端映射（TicketCategory vs TicketCategoryMap，后者含后端无的 appeal）。
 *    - 支付 failed：前端有映射、DB COMMENT 有值，但后端无写入证据。
 *    - 通知类型：前端 7 类 vs DB COMMENT 5 类，后端实际写入值 UNKNOWN。
 *
 * 注意事项：
 * 新增状态值时应在此枚举中注册，并注明所属业务模块；DB 无 CHECK，任何非法值都可能落库。
 */
public enum StatusCode {

    // 用户 (User)
    /**
     * 值：1。业务含义：用户状态正常/启用。
     * 触发角色：注册默认（UserServiceImpl.java:106）/ 管理员；前置状态：任意；后继状态：0。
     * 注意：管理端状态更新接口无值域白名单（P1），非法非 0 值会被登录判断当作正常用户。
     */
    USER_ACTIVE(1),
    /**
     * 值：0。业务含义：用户状态被封禁/禁用。
     * 触发角色：管理员（UserController.java:323-337）；前置状态：任意；后继状态：1。
     * 登录仅拦截 status==0（UserServiceImpl.java:163-164）；非 0 非法值（如 99）绕过封禁语义。
     */
    USER_BANNED(0),

    // 商家 (Merchant)
    /**
     * 值：0。业务含义：商家状态待审核（管理员审核入驻申请）。
     * 触发角色：商家申请（MerchantServiceImpl.java:179）；前置状态：无；后继状态：1 / 2。
     */
    MERCHANT_PENDING(0),
    /**
     * 值：1。业务含义：商家审核通过，正常营业中；可服务还要求 store_status==1。
     * 触发角色：管理员（MerchantServiceImpl.java:303）；前置状态：0；后继状态：2（停用）。
     */
    MERCHANT_APPROVED(1),
    /**
     * 值：2。业务含义：商家审核未通过，并联动关店。
     * 触发角色：管理员（MerchantServiceImpl.java:323）；前置状态：0 / 1；后继状态：0（重新提交）。
     */
    MERCHANT_REJECTED(2),

    // 看护员 (Keeper)
    /**
     * 值：0。业务含义：看护员状态待审核（商家/管理员审核入驻申请）。
     * 触发角色：申请（KeeperServiceImpl.java:226、248）；前置状态：无；后继状态：1 / 2。
     * 注意：DB COMMENT 写 0=offline，与本值冲突（历史遗留）；前端缺 5/6 映射。
     */
    KEEPER_PENDING(0),
    /**
     * 值：1。业务含义：看护员审核通过，可接单。
     * 触发角色：商家/管理员（KeeperServiceImpl.java:363、543）；前置状态：0；后继状态：3 / 4 / 5 / 6。
     */
    KEEPER_ACTIVE(1),
    /**
     * 值：2。业务含义：看护员审核未通过。
     * 触发角色：商家/管理员（KeeperServiceImpl.java:380、565）；前置状态：0；后继状态：0（重新提交）。
     */
    KEEPER_REJECTED(2),
    /**
     * 值：3。业务含义：看护员离线（仍属可接单集合 KEEPER_BOOKABLE_STATUSES）。
     * 触发角色：看护者自主（KeeperServiceImpl.java:409、449）；前置状态：1 / 4；后继状态：1。
     */
    KEEPER_OFFLINE(3),
    /**
     * 值：4。业务含义：看护员忙碌（仍属可接单集合 KEEPER_BOOKABLE_STATUSES）。
     * 触发角色：看护者（KeeperServiceImpl.java:403）；前置状态：1；后继状态：1 / 3。
     */
    KEEPER_BUSY(4),
    /**
     * 值：5。业务含义：看护员已主动辞职（终态，不可接单）。
     * 触发角色：看护者（KeeperServiceImpl.java:325）；前置状态：在职；后继状态：终态。
     * 前端 KeeperReviewStatus/KeeperOnlineStatus 缺 5 映射，AdminKeepers.vue 误显示为"已通过"。
     */
    KEEPER_RESIGNED(5),
    /**
     * 值：6。业务含义：看护员被商家终止雇佣关系（终态，不可接单）。
     * 触发角色：商家（KeeperServiceImpl.java:345）；前置状态：在职；后继状态：终态。
     * 前端 KeeperReviewStatus/KeeperOnlineStatus 缺 6 映射，AdminKeepers.vue 误显示为"已通过"。
     */
    KEEPER_TERMINATED(6),

    // 服务项目 (ServiceItem)
    /**
     * 值：1。业务含义：服务项目已上架/启用，用户可见可下单。
     * 触发角色：商家 / 管理员；前置状态：0；后继状态：0。前端无独立 ServiceStatus 映射，以业务代码为准。
     */
    SERVICE_ENABLED(1),
    /**
     * 值：0。业务含义：服务项目已下架/禁用，用户不可见不可下单。
     * 触发角色：商家 / 管理员；前置状态：1；后继状态：1。
     */
    SERVICE_DISABLED(0),

    // 公告 (Notice)
    /**
     * 值：1。业务含义：公告已发布，对用户可见。
     * 触发角色：管理员；前置状态：0；后继状态：0。
     */
    NOTICE_ACTIVE(1),
    /**
     * 值：0。业务含义：公告草稿/未发布，仅管理员可见编辑。
     * 触发角色：管理员；前置状态：1；后继状态：1。
     */
    NOTICE_DRAFT(0),

    // 操作日志 (OperationLog)
    /**
     * 值：1。业务含义：操作日志执行成功。
     * 触发角色：系统；前置状态：无；后继状态：终态。DB 列 INT 无默认值，写入遗漏为 NULL 会致报表漏计。
     */
    LOG_SUCCESS(1),
    /**
     * 值：0。业务含义：操作日志执行失败。
     * 触发角色：系统；前置状态：无；后继状态：终态。DB 列 INT 无默认值，无 CHECK。
     */
    LOG_FAILURE(0),

    // (通知)已读
    /**
     * 值：1。业务含义：已读。
     * 触发角色：用户 / 系统；前置状态：0；后继状态：以业务代码为准。
     */
    NOTIFICATION_READ(1),
    /**
     * 值：0。业务含义：未读。
     * 触发角色：系统（消息创建）；前置状态：无；后继状态：1。
     */
    NOTIFICATION_UNREAD(0),

    // 删除状态
    /**
     * 值：1。业务含义：已软删除；查询按 deleted_wsh=0 过滤，记录将被隐藏。
     * 触发角色：用户 / 管理员；前置状态：0；后继状态：0（恢复）。
     */
    DELETE_DELETED(1),
    /**
     * 值：0。业务含义：未删除（默认）。
     * 触发角色：系统默认；前置状态：无；后继状态：1。
     */
    DELETE_UNDELETED(0);

    /**
     * 可承接未来预约的看护者状态集合：值 [1, 3, 4] = 在职 / 离线 / 忙碌，
     * 下单、抢单、自动分配、可用性日历共用此口径；5（辞职）/6（终止）不在集合内，不可接单。
     * 全库无 CHECK，直连改库写入的非法值同样不在集合内，会被保守判定为不可接单。
     * 历史遗留：DB COMMENT 的 0=offline 与本集合及 0=待审核 的 Java 语义冲突。
     */
    public static final List<Integer> KEEPER_BOOKABLE_STATUSES = List.of(
            KEEPER_ACTIVE.getValue(), KEEPER_OFFLINE.getValue(), KEEPER_BUSY.getValue());

    private final int value;

    /**
     * 业务作用：为每个枚举常量绑定整型状态值。
     * 数据处理：value 写入不可变字段。
     * 业务规则：状态值按业务模块各自定义，不保证全局唯一。
     * 注意事项：新增常量需确认与数据库存量值一致，避免语义冲突。
     */
    StatusCode(int value) {
        this.value = value;
    }

    /**
     * Returns the integer value of this status code.
     * Used for entity field assignment and query condition comparison.
     *
     * @return the integer status value
     */
    public int getValue() {
        return value;
    }
}
