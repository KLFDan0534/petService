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
