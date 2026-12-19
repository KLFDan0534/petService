# 数据库安装与升级

## 新建学习库

直接执行 [schema.sql](../../../pet-admin/src/main/resources/db/schema.sql)。46 张表、索引、五类角色和媒体迁移台账一次建好。需要演示数据时，在空库中另行执行 [seed.sql](../../../pet-admin/src/main/resources/db/seed.sql)。[H2 脚本](../../../pet-admin/src/main/resources/h2-schema.sql) 用于测试。

## 从本次精简前的版本升级

备份并验证可恢复后，暂停写入。MySQL 的 DDL 会隐式提交，升级脚本不能整体回滚。先用旧版本处理未完结的提现与冻结余额、晚接补费、补贴订单和仍有效的折扣券。重复评价需人工核对，唯一索引不会自动清除重复行。

| 脚本 | 适用范围 |
|---|---|
| [V20261219_001__simplify_membership.sql](V20261219_001__simplify_membership.sql) | 从本次精简前的库升级，补齐审核和文件字段、会员赠券配置、评分唯一约束和订单索引，调整优惠券核销唯一键 |
| [V20261115_003__issue_indexes.sql](V20261115_003__issue_indexes.sql)、[V20261118_002__order_indexes.sql](V20261118_002__order_indexes.sql) | 旧库缺少投诉、工单或订单查询索引时使用，新库已内置 |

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
