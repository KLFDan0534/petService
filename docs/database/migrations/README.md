# 数据库安装与升级

## 新建学习库

直接执行 [schema.sql](../../../pet-admin/src/main/resources/db/schema.sql)。业务表、索引、五类角色和媒体迁移台账一次建好。需要演示数据时，在空库中另行执行 [seed.sql](../../../pet-admin/src/main/resources/db/seed.sql)。[H2 脚本](../../../pet-admin/src/main/resources/h2-schema.sql) 用于测试。

## 2026-12-30 全库校准

以当前实体、读写 SQL 和业务约束为准。已有库只补差异，保留历史字段和停用模块的原始记录。空库只建当前业务所需的表。主 Compose 和单容器构建共用同一份 `schema.sql`，有数据的卷需要显式升级。

开发环境的 `127.0.0.1:3308` 与容器网络的 `pet-mysql:3306` 指向同一个 `pet_service`。本机另有单容器配置复用该数据卷，切勿让两个 MySQL 进程同时挂载。该方案依赖本地构建材料，仓库的安装入口见[根目录说明](../../../README.md)。

1. 停止指向目标库的写入和消费，做全量逻辑备份并在独立 MySQL 8 实例恢复。检查营业时间没有重复的商家与星期组合，售后留言均有关联主记录。
2. 已有 12 月 29 日基线的库按需执行 [订单索引](V20261118_002__order_indexes.sql)、[流水类型扩容](V20261119_001__widen_wallet_tx_type.sql)、[取消固定容量](V20261230_001__drop_keeper_capacity_default.sql)、下方的售后合表及 [结构校准](V20261230_003__align_schema.sql)。缺失通知发送人的旧库如需根据历史消息推算发送人，先单独评估 [历史回填脚本](V20261228_005__notification_sender.sql)。校准脚本只补列，既有通知内容和时间保持原样。
3. 对照新库逐列核对类型、默认值、可空性和索引。按原主键逐值核验未迁移数据，按原投诉编号核验合表记录和留言归属。使用支持合表的应用重新启动，禁止旧版继续写入。校准前如需回退，使用本次变更前的完整备份在空库还原，勿覆盖新写入。

本机旧演示批次曾把留言序号当成主记录编号，既有孤儿留言，也有连到其他人的留言。[专用修复脚本](repair_20261230_demo_issue_links.sql) 只适用于该批次合表前的四张表，执行前须另存旧关联。它同时核验编号、发送人和时间，任一不符即中止。已合表的库、新库和其他批次均不要执行。缺少原订单的历史记录保留原编号，不按相近时间或新订单重新绑定。

本次本机升级已完成，详见[实际执行记录与最新备份恢复方法](V20261230_003__execution-log.md)。历史迁移记录中的旧备份路径仅供追溯，已清理的文件不能再用于回滚。

## 2026-12-31 退役八张历史表

现行建库脚本已经只创建 43 张表。仅已核验八张历史表均已停用、完成备份恢复演练的存量库使用 [V20261231_001](V20261231_001__retire_legacy_tables.sql)；新库和已执行过的库不要重复运行。

本次本机执行前后的表数、行数、备份差异和单独恢复八张表的方法见[退役执行记录与恢复说明](V20261231_001__execution-log.md)。旧备份比当前库少两条备份后写入的现行表记录，只能用于追溯或选择性恢复历史表，禁止整库覆盖当前数据。

## 2026-12-31 本机历史申请与售后关联校正（已执行）

[本机专用脚本](repair_20261231_local_history.sql)已处理核验过的 9 笔退款、6 笔提现和 6,000 条错误的订单关联。文件用于留存执行记录，不属于安装与升级步骤。新库、其他环境和已修复的库均不得执行。具体核对结果、备份位置和恢复范围见[本机校正记录](repair_20261231_local_history__execution-log.md)。

后续单独重建了 7 笔待审核退款对应的演示支付和系统暂存流水。详见[重建与恢复记录](repair_20261231_demo_payments__execution-log.md)。[只读核对 SQL](verify_20261231_demo_payments.sql)的预期值仅适用于操作完成时的本机学习库，不是其他库的验收基线。

## 工单与投诉合表

新库已使用两张表。旧库仍有 `ticket_wsh`、`ticket_message_wsh`、`complaint_wsh` 和 `complaint_message_wsh` 时，按以下顺序升级。

1. 备份并验证可恢复，暂停应用写入和消息消费。记录四张表各自的总行数，包含软删除记录。确认有空间同时存放新旧表。
2. 在 MySQL 8 客户端选中目标库，以有建表、修改表和创建例程权限的账号执行 [V20261230_002](V20261230_002__merge_complaints.sql)。脚本遇到无主记录的留言会中止。复制后核对行数，一次性改名切换，再移除旧表。DDL 会隐式提交，失败时先检查原表与中间表，勿直接删表重试。
3. 按 `ticket_wsh.kind_wsh` 分组核对两类记录数，留言通过 `ticket_message_wsh.ticket_id_wsh = ticket_wsh.id_wsh` 关联后按同样方式核对。确认历史投诉与工单同号时各自的内容、附件和已读状态正确，再启用新版应用和消费者。

对外继续使用原投诉编号。新投诉使用主键，迁入的投诉及留言分别保留旧编号。原工单中分类为 `complaint` 的记录仍属普通工单。回退时再次备份、停写和停止消费，执行 [V20261230_002 回滚](V20261230_002__rollback.sql)，核对四张表后启用旧版。回滚会拆分合并后新增的记录。

## 从本次精简前的版本升级

备份并验证可恢复后，暂停写入。MySQL 的 DDL 会隐式提交，升级脚本不能整体回滚。先用旧版本处理未完结的提现与冻结余额、晚接补费、补贴订单和仍有效的折扣券。重复评价需人工核对，唯一索引不会自动清除重复行。

| 脚本 | 适用范围 |
|---|---|
| [V20261228_006](V20261228_006__merchant_default_max_pets.sql) | 门店表缺少 `default_max_pets_wsh` 时添加，每人初始上限为 10 只 |
| [V20261230_001](V20261230_001__drop_keeper_capacity_default.sql) | 移除寄养员表固定的 5 只默认值。新申请由服务写入门店上限，已保存的容量不变 |
| [V20261219_001__simplify_membership.sql](V20261219_001__simplify_membership.sql) | 从本次精简前的库升级，补齐审核和文件字段、会员赠券配置、评分唯一约束和订单索引，调整优惠券核销唯一键 |
| [V20261115_003__issue_indexes.sql](V20261115_003__issue_indexes.sql)、[V20261118_002__order_indexes.sql](V20261118_002__order_indexes.sql) | 旧库缺少索引时按需使用，前者仅适用于合表前的四表结构 |

在有创建例程和修改表权限的 MySQL 客户端中选中目标库，再执行 `SOURCE docs/database/migrations/V20261219_001__simplify_membership.sql`。核对脚本输出的待处理数量、套餐与赠券配置后再切换版本。旧套餐默认每次开通或续费赠一张满 100 减 10 的券，已配置的方案保持原样。旧表、原始订单、流水和用户已领券保留。旧数据库请勿导入示例数据。

更早版本按实际差异选用历史脚本。不要批量执行整个目录，其中包含回滚脚本。

## 历史归档脚本（**禁止作为当前初始化方案、禁止执行**）

以下文件位于 `.workbuddy-ai/tmp/dbaudit/backup_deleted/`，为审计中间产物/历史归档，**不属于当前初始化流程**，compose 与 `spring.sql.init` 均未引用：

| 归档文件 | 状态 | 风险 |
|---|---|---|
| `docs/2026-11-03-boarding-unit-migration.sql` | 历史归档，禁止执行 | 会把 `unit_wsh` 从 `天/day` 改成旧单位 `boarding`，回滚段还会改回 `day` |
| `docs/2026-11-09-night-pricing-checkout-migration.sql` | 历史归档，内容正确但已废弃 | 头部注明「本地演示库增量迁移、不适用于线上历史库」；当前正式版本为 `V20261110_001__pricing_unit_unify.sql` |
| `docs/2026-11-03-merge-delivered-into-received.sql`、`2026-11-03-order-keeper-nullable.sql`、`2026-11-05-drop-keeper-price.sql` | 历史归档 | 与计价单位无关，勿作为当前脚本 |
| `database/full-schema.sql` | 历史归档，禁止执行 | `unit_wsh DEFAULT '次'`，INSERT 全为 `'day'`，会重建旧口径全库 |
| `database/fix-missing-tables.sql`、`database/seed-missing-tables.sql` | 历史临时脚本 | 后者 INSERT `'day'` |
| `database/complete_schema.sql`（归档版） | 历史归档 | 未合并按夜迁移列、注释乱码 |
| `pet-admin/target/classes/db/{schema,seed}.sql`、`h2-schema.sql`（归档副本） | 编译产物副本 | 归档附带，非源 |

另 `.workbuddy-ai/tmp/dbaudit/live_schema_dump.sql` 为实库只读快照（审计中间产物），`*.tsv` / `diff_*.txt` 为结构比对中间产物，均不得作为初始化方案。

## 待业务确认项（不伪造完成状态）

服务 `1, 2, 3, 9, 29, 30, 36` 与历史订单 `60, 61, 62, 16, 42, 56` 按阶段 D 审批保留原值，列入异常清单；未自动映射、未回填快照。详见 `docs/audit/pricing-system-final-report.md`。
