# V20261125_001 执行记录：refund_wsh 增加 reject_reason_wsh

- **执行时间**：2026-11-25 09:58（GMT+8）
- **目标库**：`pet_service` @ `127.0.0.1:3308`（容器 `pet-mysql`，MySQL 8.0，本地开发库）
- **执行方式**：`docker exec -i pet-mysql mysql -uroot -proot pet_service < V20261125_001__refund_reject_reason.sql`
- **回滚脚本**：`V20261125_001__rollback.sql`

## 背景

管理端驳回退款只有「拒绝」一个动作，既不收集理由也无处存储：

- `RefundController.reject(id)` 无请求体；
- `refund_wsh` 没有可写驳回原因的列；
- 用户侧只能看到「未通过审核」，客服无法追溯。

因此补一列 `reject_reason_wsh VARCHAR(500) NULL`（与 `reason_wsh` 口径一致），
管理端驳回时必填，落库并同步发一条站内信给下单用户。

## 执行结果

步骤 0 前置基线：

```
refund_rows = 98
status_wsh: completed 72 / rejected 9 / approved 9 / pending 8
```

步骤 1 加列：`ALTER TABLE refund_wsh ADD COLUMN reject_reason_wsh VARCHAR(500) NULL ... AFTER reason_wsh`

步骤 2 后置校验：

```
COLUMN_NAME         COLUMN_TYPE    IS_NULLABLE  COLUMN_DEFAULT
reject_reason_wsh   varchar(500)   YES          NULL
refund_rows_after = 98   （与基线一致，未触碰既有数据）
```

## 影响与兼容性

- 仅新增可空列，不改既有列与数据；历史 9 条 `rejected` 记录该列为 NULL，
  前端按「商家未填写原因」降级展示。
- 新列生效前，旧后端仍可正常驳回（不写该列），前端传的 body 会被忽略 —— 无破坏性窗口。
- 需要**重启后端**（`RefundServiceImpl` 已注入 `NotificationService`，且 `reject` 接口改为接收请求体）。

---

## 生产库执行（2026-12-02）

- **执行时间**：2026-12-02 10:39（GMT+8）
- **目标库**：`pet_service` @ 阿里云 ECS `8.148.223.70`（容器 `pet-mysql`，MySQL 8.0.46）
- **执行方式**：阿里云云助手 `RunShellScript`（SSH 已全部失效），SQL 经 base64 传输，
  远端落盘后校验 sha256 与本地一致：`4d914b45d6bb7724acadda1b9fe5c0738840c4585c4c23ec610987aab9af3437`
- **备份**：`/opt/backup/db-20261202-103851/refund_wsh.sql`（2971 字节，含 `CREATE TABLE` + 1 条 `INSERT`）

迁移前基线：

```
rows = 5   amount_sum = 1640.00
status_wsh: completed 2 / pending 1 / rejected 1 / approved 1
```

步骤 2 后置校验：

```
COLUMN_NAME         COLUMN_TYPE    IS_NULLABLE  COLUMN_DEFAULT
reject_reason_wsh   varchar(500)   YES          NULL
refund_rows_after = 5   （与基线一致）
```

列注释正常落库：`驳回原因（管理端填写，驳回时随站内信告知用户）`，位置在 `reason_wsh` 之后。

幂等性：重复执行同一脚本一次，`EXIT=0` 无报错，`reject_reason_wsh` 列数仍为 1。

> 生产库 refund 仅 5 行（本地开发库 98 行），故两处基线数字不同，属正常。
