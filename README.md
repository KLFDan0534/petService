# 宠物寄养服务平台

这是一个以寄养履约为主线的学习项目。可以分别登录宠物主、商家、看护者、客服和管理员账号，观察一次下单如何经过报价、支付、抢单或派单、到店交接、照护、接走、结算与评价。

## 本地启动

准备 JDK 17、Maven、Node.js 22.12 或以上版本、npm 和 Docker Compose。在项目根目录执行命令。已有 `.env` 时保留原文件，首次配置可复制 [.env.example](.env.example)，填写数据库连接和独立的 `JWT_SECRET`。仅在本机学习环境使用演示账号和默认中间件配置。

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
docker compose up -d
docker compose ps
```

[Compose](docker-compose.yml) 负责启动中间件。MySQL 首次初始化空数据卷时只执行 [schema.sql](pet-admin/src/main/resources/db/schema.sql)，其中已包含 46 张表、索引、角色和迁移台账。需要演示数据时，从仓库根目录启动 MySQL 客户端，连接 `127.0.0.1:3308`，选中空的 `pet_service` 库后执行以下命令。

```sql
SOURCE pet-admin/src/main/resources/db/seed.sql
```

**已有业务数据的库**先备份，按[升级说明](docs/database/migrations/README.md)核对历史业务并执行对应增量脚本。不要导入演示数据。重启 Compose 不会更新已有数据卷的表结构。

在根目录启动后端，Spring Boot 会从当前工作目录加载 `.env`。

```powershell
mvn clean package
java -jar pet-admin/target/pet-admin-1.0.0.jar
```

再打开一个终端启动前端。

```powershell
Set-Location frontend
npm ci
npm run dev
```

打开 [网页](http://localhost:5173)、[Swagger](http://localhost:8090/swagger-ui.html) 或 [OpenAPI JSON](http://localhost:8090/api-docs)。前端开发服务器将 `/api` 转发至后端 8090，将 `/minio` 转发至 9000。

| 组件 | 本机端口 | 观察重点 |
|---|---|---|
| MySQL | 3308 | 订单状态、支付单、资金流水和评分唯一约束 |
| Redis 7 | 6379、6380、6381 | 缓存和 Agent 一次性预约凭证 |
| Redis Sentinel | 26379、26380、26381 | 应用通过 `petMaster` 查找主库。确保宿主机和容器能访问哨兵返回的 `host.docker.internal` 与对应端口 |
| RabbitMQ | 5672，管理台 15672 | 订单超时、异步通知与消费去重 |
| MinIO | 9000，控制台 9001 | 头像、服务图片、资质和工单附件 |
| SSE | 随后端 8090 | 订单变化、消息通知和 Agent 流式响应 |

## 跑一次完整预约

以下账号来自[本地演示数据](pet-admin/src/main/resources/db/seed.sql)，仅适用于新建学习库。建议用不同浏览器配置文件分别登录，避免同一站点共用登录状态。

1. **商家 `merchant1`** 查看门店位置、营业状态、服务、看护者和资质。定位功能按环境配置 `GAO_MAP_API_KEY` 与 `GAO_MAP_SECURITY_CODE`，演示门店坐标需要与实际打卡地点匹配。
2. **看护者 `keeper1`、`keeper2` 或 `keeper3`** 在 `/keeper-workflow` 完成上班打卡。演示数据提供了三份独立的已审核资质。抢单、指派和改派都校验在岗状态、资质、时间及容量。
3. **宠物主 `owner`** 在个人中心设置六位支付密码，给演示钱包充值。从服务详情预约，或打开 `/ai/agent` 查询时段、选券并确认预约。寄养按夜计算，也支持按次、按小时的服务。系统会重新检查价格、宠物归属和预约冲突。
4. **本人付款**。确认预约后打开支付页，输入支付密码并点击确认支付。请勿将密码发给助手。订单支付后，看护者可以抢单，商家可以指定负责人，也可以观察超时自动分配。
5. **履约与评价**。照护师在「可抢订单」旁点「刷新」只重新查询抢单池首页。抢单池统一使用 `GET /api/orders/pool/scroll`。在「我的订单」核对交接码，从订单卡片直接联系主人或上传照护动态，也可进入「订单工作区」切换订单。最后用独立接走码确认完成。宠物主可对已完成订单评分。管理端可以查看订单、支付与资金流水。
6. **客服 `support1`** 在 `/merchant/support/dashboard` 处理工单、投诉和在线咨询。**管理员 `admin`** 在 `/admin/dashboard` 查看汇总并处理平台事务。

会员开通或续费一次性赠 1 至 2 张满减券。示例月卡赠 1 张，季卡赠 2 张，券有效期最长 30 天，受模板到期日限制。演示提现只需金额，提交成功后立即扣减站内余额并记录流水，不会向外部账户转账。

## 代码入口

| 目录 | 适合阅读的内容 |
|---|---|
| [pet-core](pet-core/src/main/java/com/pet) | 用户、角色、鉴权、公共类型、Redis、RabbitMQ 和 SSE |
| [pet-business](pet-business/src/main/java/com/pet) | 服务可约性、订单与履约、支付退款、会员券、考勤和工单 |
| [pet-ai](pet-ai/README.md) | 智能客服、照护建议、报告、Agent 查价与确认下单。配置 `ZHIPU_API_KEY`、`ZHIPU_ENDPOINT` 和支持工具调用的 `ZHIPU_MODEL` |
| [pet-admin](pet-admin/src/main) | Spring Boot 启动入口、管理统计、配置和数据库脚本 |
| [frontend](frontend/src) | Vue 页面、角色路由、请求封装与状态管理 |

## 管理后台页面

[路由表](frontend/src/router/index.js)中保留 28 个管理页面。客服工作台和看护者工作流使用各自的角色入口。

| 用途 | 页面 |
|---|---|
| 经营与履约 | 仪表盘、订单、看护者、考勤、宠物 |
| 账号与审核 | 用户、角色、商家、实名审核、资质审核、内容审核 |
| 服务与运营 | 宠物分类、服务分类、广告横幅、公告、通知 |
| 客服 | 工单、投诉 |
| 会员营销 | 优惠券、会员套餐、会员用户、会员订单 |
| 资金 | 支付、退款、钱包、资金流水 |
| 运维 | 操作日志、文件列表 |

文件列表用于查找 MinIO 上传记录，支持按文件名筛选和分页。下载接口只允许上传者和管理员访问。工作台保留订单数量与收入汇总，资金明细可从流水核对。

## 回归检查

后端在根目录运行 `mvn clean test`。评分并发测试需要能创建临时库的 MySQL，可通过 `MYSQL_CONC_HOST`、`MYSQL_CONC_PORT`、`MYSQL_CONC_USER` 和 `MYSQL_CONC_PASSWORD` 指向独立测试实例。前端在 `frontend` 目录执行 `npm run test` 和 `npm run build`。
