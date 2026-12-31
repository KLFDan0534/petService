# petService 全局数据模型状态字典

> 本文记录 2026 年 11 月的历史版本。精简后的表结构以 [schema.sql](pet-admin/src/main/resources/db/schema.sql) 为准，当前功能和升级步骤见 [README](README.md)。

> 依据：`.workbuddy-ai/audit/reports/04-status.md`（24 节权威素材）+ `05-cross-evidence.md` 交叉复核。
> 每条状态均附 `文件:行号` 证据。全项目数据库**无任何 CHECK 约束**——所有状态字段（varchar/tinyint/int）均可在直连改库时写入任意值，业务正确性完全依赖应用层的常量定义、白名单与前置态 CAS 判断。

---

## 0. 全局约束基线

| 项 | 结论 |
|---|---|
| 状态定义形式 | 以 `final class + public static final String` 常量为主；仅 `StatusCode` 为 `enum` |
| DB 层枚举校验 | **无 CHECK**；状态列为 `varchar(20)` / `tinyint` / `int`，部分有 DEFAULT 与 COMMENT |
| 合法值来源 | 常量类字段 + Service `if` 白名单 + CAS `WHERE status=<前态>` |
| 非法值入库 | 接口路径多被白名单/CAS 拦截；直连改库可写入任意值，导致后续 CAS 落空、业务卡死 |
| 状态迁移模式 | 统一 CAS：`UPDATE ... WHERE id=? AND status=<前态>`，affected=0 抛"状态已变化" |
| 角色触发 | 用户（付款/取消/发起退款）、商家/看护者（接单/服务/审核）、系统（超时/自动确认）、管理员（手动修正/审核） |

---

## 1. 订单状态 `pet_order_wsh.status_wsh`

**定义**：`OrderStatus.java:37-77`，`final class + String`（非 enum）。DB：`VARCHAR(20) DEFAULT 'pending'`，COMMENT 9 值（schema.sql:187），无 CHECK。

**合法值、含义、触发角色、前置/后继**：

| 值 | 含义 | 触发角色 | 前置状态 | 后继状态 |
|---|---|---|---|---|
| `pending` | 待付款 | 用户下单 | 无（OrderServiceImpl.java:524） | `paid`/`cancelled` |
| `paid` | 已付款 | 支付系统 | `pending` | `confirmed`/`cancelled`/`refunding` |
| `confirmed` | 已接单 | 商家/看护者/系统自动 | `paid` | `received`/`cancelled` |
| `received` | 已接收（凭交接码） | 看护者 | `confirmed` | `in_progress` |
| `in_progress` | 服务中 | 看护者 | `received` | `completed` |
| `completed` | 已完成 | 看护者/系统 | `in_progress` | 终态 |
| `cancelled` | 已取消 | 用户/商家/系统超时 | `pending`/`paid` | 终态 |
| `refunding` | 退款中 | 用户发起 | `paid`/`confirmed`/`received`/`in_progress` | `refunded`/回退 |
| `refunded` | 已退款 | 未接收直接退款 / 管理员审核完成 | `refunding` | 终态 |

**流转图**：
```
pending --付款--> paid --接单/指派--> confirmed --交接码--> received --开始照片--> in_progress --完成--> completed
  |                    |
  +--取消--> cancelled  +--退款申请--> refunding --退款完成--> refunded
                                          +--驳回--> 回退(退款前状态：paid/confirmed/received/in_progress)
未接收（paid/confirmed 且 received_at 为空）直接自动退款完成；已接收/服务中进入 pending 由管理员审核
管理端手动接口仅允许: confirmed -> received -> in_progress（MANUAL_TRANSITIONS，OrderStatus.java:74-77）
```

**流转取证**：`pending→paid` PaymentServiceImpl.java:320-328；`paid→confirmed` OrderServiceImpl.java:858-862/900-903；`confirmed→received` :1290-1315（交接码 CAS）；`received→in_progress` :1394-1408（开始照片 CAS）；`in_progress→completed` :1471-1472/1597-1601；`paid/confirmed/received/in_progress→refunding` RefundServiceImpl.java（白名单 `REFUNDABLE_ORDER_STATUSES`，未接收的 PAID/CONFIRMED 直接自动完成退款，RECEIVED/IN_PROGRESS 进入待管理员审核）+ CAS；管理员修正 `updateOrderStatus()` OrderServiceImpl.java:1673-1704（白名单 :106-110 + `guardManualStatusUpdate()` :1719-1727 禁止跳步/倒退/碰资金态）。

**权限**：管理员手动修正仅 `confirmed→received→in_progress`，不得触碰 paid/completed/cancelled/refunding/refunded（资金态必须走专用接口）。

**历史遗留**：`delivered` 在 Java 全项目 grep 无任何匹配，`OrderStatus.java:35` 明确"主人不需要手动标记已送达"；DB 仅有 `delivered_at_wsh` 时间戳快照字段，非状态值。

**前后端对照**：`statusMaps.js:2-12` 9 值键与后端一致；`AdminOrders.vue` 筛选 tab 已补齐 `received`/`refunding`/`refunded`。

**非法值行为**：接口写入均有白名单/CAS，非法值抛 400；直连改库写 `foo` 后 DB 接受，但所有 CAS 落空 → 订单永久卡死。

---

## 2. 支付状态 `payment_wsh.status_wsh`

**定义**：**无常量类**，硬编码字面量于 `PaymentServiceImpl.java:220/282/391`。DB：`VARCHAR(20) DEFAULT 'pending'`，COMMENT `'pending/success/failed'`（schema.sql:316），无 CHECK。

| 值 | 含义 | 触发角色 | 前置 | 后继 |
|---|---|---|---|---|
| `pending` | 待支付 | 支付系统创建（:220） | 无 | `success` |
| `success` | 支付成功 | 支付回调（:282、:391） | `pending` | 终态 |
| `failed` | 支付失败 | **UNKNOWN** | UNKNOWN | UNKNOWN |

**流转**：`pending→success` CAS（:282-286、:391-395）+ 同订单旧支付单幂等重读（:290、:398）。
**历史遗留**：`failed` 在 schema 注释与前端映射存在，但 `PaymentServiceImpl` 全文件无 `setStatus("failed")`，缺支付失败回调用例，判定为"预留未用或失败路径缺失"UNKNOWN。
**前后端对照**：前端 `PaymentStatus`（statusMaps.js:122-126）3 值与 schema 一致，但后端实际只产生 `pending`/`success` → **部分不一致**（`failed` 前端有映射、后端无写入证据）。
**非法值行为**：无外部写接口，均由支付流程内部固定值写入；直连改库写非法值→`"success".equals(...)` 为 false，走未支付分支，语义错乱。

---

## 3. 退款状态 `refund_wsh.status_wsh`

**定义**：`RefundStatus.java:19-34`，String 常量。DB：`VARCHAR(20) DEFAULT 'pending'`，COMMENT 4 值（schema.sql:331），无 CHECK，Java 与 DB 完全一致。

| 值 | 含义 | 触发角色 | 前置 | 后继 |
|---|---|---|---|---|
| `pending` | 退款申请中（已送达/服务中订单待管理员审核） | 用户（未送达订单会在同一事务内继续自动流转，不落为终态） | 无 | `completed`/`rejected`（`approved` 仅事务内过渡） |
| `approved` | 审核通过（事务内过渡态，仅兼容历史遗留记录） | 管理员审核通过 / 未送达订单直接退款自动通过 | `pending` | `completed` |
| `completed` | 退款完成（资金退回，MQ 异步通知用户） | 未送达直接退款自动完成 / 管理员通过退款（approve 同事务直接完成） | `pending`/`approved` | 终态 |
| `rejected` | 审核拒绝（订单回退退款前状态） | 管理员（驳回原因必填） | `pending` | 终态 |

**流转图**：`pending --通过（确认弹窗后同事务转账）--> completed`；`pending --驳回--> rejected`（订单 refunding 同步回退至退款前状态 paid/confirmed/received/in_progress）。`approved` 仅作为事务内过渡态并兼容历史数据，不再作为独立可停留状态。
**补充字段**：`reject_reason_wsh`（管理员驳回原因，随站内信告知用户）、`merchant_reason_wsh`（商家后台针对待审核退款提交的申诉理由，供管理员审核查看，不改变退款状态；用户端接口不下发）。
**权限**：审核（approve/reject）限管理员（`complete` 保留兼容历史 `approved` 记录）；商家仅可查看本店退款并提交申诉理由；未送达订单（PAID/CONFIRMED 且无接收时间）由系统直接自动退款。
**通知**：用户发起退款后事务提交后投递 `order.refund.apply` MQ，消费者 `OrderRefundApplyListener` 给订单所属商家创建站内通知（发起用户、订单号、金额、原因）；退款完成后（含直接退款）投递 `order.refund` MQ，消费者 `OrderRefundCompleteListener` 异步创建用户站内通知并返还优惠券。
**前后端对照**：`statusMaps.js:15-20` 4 值完全一致。
**非法值行为**：审核接口前置态判断 + CAS，非法目标值无外部入口；直连改库写非法值→`in(RefundStatus.PENDING, APPROVED)` 查询漏单。

---

## 4. 用户账号状态 `user_wsh.status_wsh`

**定义**：`StatusCode.java:24-26` enum，`USER_ACTIVE(1)` / `USER_BANNED(0)`。DB：`tinyint`。
**合法值**：`1`=正常、`0`=封禁。
**风险（P1，X-04 复核降级）**：`UpdateUserStatusRequestDTO` 无值域白名单，可写任意整数绕过封禁语义；但仅管理员接口可达、不构成提权，定 P1。直连改库写其他整数后，`USER_BANNED.equals(...)` 判断为 false，封禁失效。
**前后端**：管理端 `AdminUsers.vue` 使用状态映射，需核对是否覆盖 0/1 之外值。

---

## 5. 实名认证状态 `user_wsh.real_name_status_wsh`
**定义**：`StatusCode` 相关常量 + Service 字面量。合法值含待审核/通过/拒绝（具体值以 `RealNameReviewServiceImpl` 为准，04-status.md:151-175）。
**风险**：无值域白名单，管理员可写任意值（P1，与用户状态同类问题）。

---

## 6. 商家入驻审核状态 `merchant_wsh.status_wsh`
**定义**：`StatusCode` + `MerchantStoreConstants`。值域为待审核/通过/拒绝类语义（04-status.md:176-197）。
**权限**：入驻审核由管理员/运营触发。

## 7. 看护者状态 `keeper_wsh.status_wsh`（审核 + 在职 + 在线）
**风险（P1，X-07 确认三方语义分裂）**：
- DB 注释定义 0=offline，代码枚举定义 0=待审核 —— **语义冲突**。
- 前端 `statusMaps.js` 缺 5/6 两个映射值，离职/终止状态被前端误标"已通过"。
- `KeeperOnlineStatusRequestDTO.status_wsh` 为 String 而 `Keeper.status_wsh` 为 Integer，`KeeperController.java:577` 解析无捕获，非法值触发未捕获异常。
**前后端**：三方（DB 注释 / enum / 前端映射）不一致，需统一。

## 8. 资质审核状态 `qualification_wsh.status_wsh`
待审核/通过/拒绝（`ReviewStatus` 体系，04-status.md:227-248）。审核操作限管理员。

## 9. 内容/评价审核状态 `content_review_wsh.status_wsh`
`ReviewStatus.java:28-33`，值含 pending/approved/rejected 类（04-status.md:249-270）。`ContentReviewServiceImpl.java:86/99/114` 有前置态 if。

## 10. 投诉处理状态 `ticket_wsh.status_wsh`
`kind_wsh = 'complaint'` 时，待处理（`pending`）可受理为 `processing`。两种状态均可解决为 `resolved` 或驳回为 `rejected`，结案后不能变更结论。

## 11. 会员状态族
| 子域 | 表/字段 | 定义位置 |
|---|---|---|
| 11.1 用户当前会员 | `user_membership_wsh.status_wsh` | 04-status.md:296-303 |
| 11.2 会员订单（已下线，2026-12-28 删表） | ~~`membership_order_wsh.status_wsh`~~ | :304-311 |
| 11.3 会员套餐 | `member_plan_wsh.status_wsh` | :312-319（`MemberPlanStatusRequestDTO` 白名单） |
| 11.4 权益使用 | `membership_benefit_usage_wsh.usage_status_wsh` | :320-322 |
| 11.5 会员事件 | `membership_event_wsh.event_status_wsh` | :323-327 |

## 12. 服务状态 `pet_service_wsh` / `service_category_wsh`
服务项上下架、分类显隐，值见 04-status.md:328-344；`MemberPlanStatusRequestDTO`/`MerchantStatusRequestDTO` 类请求有白名单。

## 13. 宠物 / 预约 / 任务 / 文件状态
经全项目 grep **确认无独立状态字段**（04-status.md:345-354）；预约复用订单状态，文件无状态列。

## 14. 消息/通知已读状态
`Notification.is_read_wsh` / `NoticeRead`，`StatusCode` 0/1（04-status.md:356-367）。

## 15. 看护者门店营业状态 `merchant_wsh.store_mode_wsh / store_status_wsh`
`MerchantStoreConstants`，04-status.md:368-383；与看护者在线状态存在语义交叉，需注意区分。

## 16. 提现状态 `withdrawal_wsh.status_wsh`
04-status.md:384-402；提现状态硬编码无常量（P1-9），审核/打款由财务触发。

## 17. 工单状态 / 分类 / 优先级 `ticket_wsh`
`kind_wsh = 'ticket'` 时，待处理（`pending`）可分配为 `processing`。两种状态均可解决为 `resolved`，完成后才能关闭为 `closed`。历史分类 `category_wsh = 'complaint'` 仍按普通工单处理。

## 18. 优惠券状态族
| 子域 | 说明 |
|---|---|
| 18.1 券模板 `coupon_template_wsh.status_wsh` | int 0/1（:424-429） |
| 18.2 用户券 `user_coupon_wsh.status_wsh` | 字符串（:430-437） |
| 18.3 核销记录 `coupon_usage_wsh.status_wsh` | :438-442 |

## 19. 操作日志状态 `operation_log_wsh.status_wsh`
04-status.md:443-451，记录操作成功/失败。

## 20. 删除标记 `deleted_wsh`（各表）
`@TableLogic` + 全局配置 `logic-delete-field: deleted_wsh / 1 / 0`（application.yml:129-133）。`user_role_wsh.deleted_wsh` 为 int 而其余 tinyint（complete_schema.sql:1030）。

## 21. AI 会话状态 `agent_session_wsh.status_wsh`
**风险（P1，X-19）**：字符串直写、无白名单、大小写双轨（如 `active`/`ACTIVE`），静默降级丢槽位（04-status.md:461+）。

## 22. 其他状态域
实名状态（5）、商家审核（6）、资质（8）、内容审核（9）、投诉（10）、工单分类/优先级（17）等完整合法值与流转见 `04-status.md` 对应章节。

---

## 23. 前后端状态不一致汇总（5 处）

| # | 状态域 | 不一致内容 | 依据 |
|---|---|---|---|
| 1 | 看护者状态 | DB 注释 0=offline vs 代码 0=待审核；前端缺 5/6 映射，离职/终止误标"已通过" | X-07、04-status.md:198-226 |
| 2 | 订单筛选 tab | `AdminOrders.vue:190-196` 缺 `received`/`refunding`/`refunded` | 04-status.md:21+ |
| 3 | 工单分类 | 已统一前端分类映射，正式投诉由服务端按流程区分 | 05-cross-mapping-b.md |
| 4 | 支付状态 | `failed` 前端有映射（`statusMaps.js:122-126`），后端无写入证据 | 04-status.md:77-100 |
| 5 | 通知类型 | 前端 7 值 vs 后端 5 值 | 04-status.md、05-cross-mapping-b.md |

## 24. 状态安全结论
- **接口写入安全**：订单、退款、支付状态均有常量 + 白名单 + CAS，外部接口无法写入非法状态。
- **无白名单的不可信写入**：用户 status、实名 status、AI 会话 status（前两者仅管理员可达，定 P1；AI 会话为 P1）。
- **直连改库风险**：全项目 DB 无 CHECK，任何状态列可被写入任意值；CAS 条件落空后订单/退款永久卡死，需人工修复。
