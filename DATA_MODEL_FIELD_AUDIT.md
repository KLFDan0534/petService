# petService 全局数据模型审计与注释完善报告

> 本文记录 2026 年 11 月的历史版本。精简后的表结构以 [schema.sql](pet-admin/src/main/resources/db/schema.sql) 为准，当前功能和升级步骤见 [README](README.md)。

> 审计日期：2026-11-25　|　审计方式：6 份独立子代理报告 + 3 份交叉验证报告，主理人统一复核
> 证据原则：以真实代码为依据、以数据库为验证依据、以业务流程为解释依据、以最小测试为行为依据。所有结论附 `文件:行号` 或 SQL 原文；无法确定处标 `UNKNOWN`，不编造。

---

## 一、全局数据模型概览

### 1.1 技术栈与字段约定
- Java 17 + Spring Boot 3.2.5 + MyBatis-Plus + MySQL 8 + Redis + RabbitMQ + MinIO；前端 Vue3 + Vite + Pinia。
- 数据库字段 / 实体 / DTO / 前端传输字段统一 `_wsh` 后缀。
- 8 个后端模块：`pet-admin`（管理端）、`pet-ai`、`pet-business`（核心业务）、`pet-common`、`pet-framework`、`pet-security`、`pet-system`、`pet-web`（无 Java 源码）；`pet-allinone` 无 Java 源码。
- 状态体系以 `final class + public static final String` 常量为主，仅 `StatusCode`、`UserProfileAction` 为真 `enum`。全项目数据库**无任何 CHECK 约束**，枚举取值靠常量类 + Service `if` 判断。

### 1.2 审计统计（真实扫描，非估算）

| 统计项目 | 数量 |
|---|---:|
| Entity 类 | 51 |
| DTO 类（类名 `*DTO.java`） | 155 |
| 其他数据类（VO/Result/Detail/State 混放于 dto 目录） | 18 |
| VO 类（类名 `*VO.java`） | 21 |
| Request 类（以 `*RequestDTO.java` 命名，计入 DTO） | 已含于 155 |
| Response 类（以 `*Response.java`/`*ResponseVO.java` 命名） | 已含于 DTO/VO |
| Query 类（以 `*QueryDTO.java` 命名，计入 DTO） | 已含于 155 |
| Enum 类 | 2（`StatusCode`、`UserProfileAction`） |
| 状态/常量类（String 常量容器） | 15 |
| 目标类合计 | 262 |
| 总字段数（含常量字段） | 约 2246 |
| 已完成分析字段 | 2246（6 份报告全覆盖） |
| 已添加或完善注释字段 | 2156 字段 + 97 常量（含终检补漏的 GeoConfigResponseDTO 6 字段） |
| 存在 UNKNOWN/待确认的字段 | 约 94 |
| 发现的数据模型问题 | 见第五节分级清单 |

> 终检覆盖率：243 个目标文件类注释 100%（0 缺失）、2058 个字段注释 100%（0 缺失）。

### 1.3 扫描清单与排除范围
- **清单文件**：`.workbuddy-ai/audit/inventory.txt`（262 个目标类完整路径）。
- **逐字段表**：`.workbuddy-ai/audit/FIELD_TABLES_MERGED.md`（2227 条 9 列字段记录，程序化合并自 6 份报告）。
- **原始报告**：`.workbuddy-ai/audit/reports/`（01-entity、02-dto-core、02-dto-other、03-vo、04-status、05-cross-evidence、05-cross-mapping-a、05-cross-mapping-b）。
- **排除范围**：`target/`、`node_modules/`、`.workbuddy-ai/tmp/`（40+ 临时备份脚本）、`.workbuddy/backup_20260913`、`pet-allinone`/`pet-web`（0 Java 源文件）、第三方依赖与 Lombok 生成代码。
- **有效数据库脚本**：29 个（`docs/database/complete_schema.sql` + 25 个 migrations + `pet-admin/src/main/resources/db/schema.sql` + `seed.sql` + `h2-schema.sql`）。

### 1.4 注释实施与验证结果
- 8 个注释代理分 2 批并行，文件所有权显式互斥，主理人期间只读核验。
- **改动规模**：246 个 Java 文件，13574+ 行新增 / 541 行删除（删除行为旧注释替换）。
- **零业务改动校验**：`.workbuddy-ai/audit/verify_no_code_change.py` 剥离全部 JavaDoc 并按非空行序列比对 HEAD —— 244 个改动文件中 **242 个代码完全一致**；仅 2 个文件（`RabbitMQConfig.java`、`MessageSender.java`）为本次审计**之前已存在**的未提交业务改动（新增退款死信队列，时间戳 `2026/11/25 11:45` 早于本任务），与注释工作无关。
- **编译验证**：`mvn -q -DskipTests -Dmaven.test.skip=true compile` → `COMPILE_EXIT=0`，编译通过。

---

## 二、字段约束分类清单

以下按五类约束分级，每类的完整字段明细见 `FIELD_TABLES_MERGED.md`，本节列出判定标准与代表性字段。

### 2.1 强制约束字段（HARD）
**判定标准**：数据库 NOT NULL/UNIQUE/CHECK/外键/类型长度、Java Bean Validation 注解、枚举反序列化限制、Service 明确拒绝。
- 主键：50 个 `@TableId(type=IdType.AUTO)` 对应 DB `bigint AUTO_INCREMENT`；`AgentSession.session_id_wsh` 例外为 `IdType.INPUT`，由 `AiChatHistoryService.java:92-93` 生成去横线 UUID。
- 唯一约束：`user_wsh.username`、`payment_wsh.pay_no`、`pet_order_wsh.order_no`、`wallet.user_id` 等（详见 01-entity.md:43-44）。
- Bean Validation：DTO 中 86 处注解强制（HARD 23 + HARD&LOGICAL 15 于核心业务，外围 48）。
- 旧知识库外键随文档表与向量表一并移除。
- 违反结果：注解校验由 `@Valid` 触发（缺失则失效，见 P1-X06）；DB 约束违反抛 SQL 异常；Service 白名单拒绝抛 `BusinessException`（默认 code=500，见 P1-X08）。

### 2.2 业务逻辑约束字段（LOGICAL）
**判定标准**：DB 允许存任意值，但 Service `if` 白名单/前置态判断限制取值。
- 订单状态 `PetOrder.status_wsh`：合法值 pending / paid / confirmed / received / in_progress / completed / cancelled / refunding / refunded（`OrderStatus.java:44-61`），流转受 `MANUAL_TRANSITIONS`（:74-77）约束；DB 无 CHECK。
- 退款状态 `Refund.status_wsh`（`RefundStatus.java:26-33`）、内容审核状态、收藏类型、服务计费单位、支付方式等。
- 非法值：可写入数据库，但业务状态判断通常不覆盖，可能导致订单卡在无法流转的状态。

### 2.3 软约定字段（SOFT）
**判定标准**：项目内常见取值但无强制校验；其他值可保存，可能影响统计/筛选/展示。
- `StatusCode` 系列（用户/商家/看护者/服务项等 `int` 状态）：`StatusCode.java:20-107`，DTO 多为 `Integer`，非枚举反序列化，DB 无 CHECK。
- 通知类型 `Notification.type_wsh`、AI 报告类型 `AiReport.type_wsh`：DDL 注释与代码注释不一致（见 P2）。
- 来源字段 `source`、操作类型等字符串约定值。

### 2.4 自由字段（FREE）
**判定标准**：无枚举、无业务限制的自由输入，但需检查长度/空值。
- 昵称、备注、描述、地址、文件内容、留言等。示例：`Tip.message_wsh` DB `varchar(200)` 比 Entity `@Size(max=500)` 更严（P1-X11）；`operation_log` 多列长度 50 vs 64 漂移（P1-X09）。

### 2.5 自动生成字段（AUTO）
**判定标准**：ID、时间戳、业务流水号、统计字段，由框架或应用显式生成。
- 时间戳：`MyBatisPlusConfig.java:43-56` 用 `strictInsertFill` 填 `created_at_wsh`/`updated_at_wsh`，`strictUpdateFill` 填 `updated_at_wsh`；DB 另有 `DEFAULT CURRENT_TIMESTAMP`/`ON UPDATE CURRENT_TIMESTAMP`。
- 订单号：`OrderServiceImpl.java:2770-2774`，`ORD+yyyyMMdd+8位UUID`；支付号 `PAY+16位UUID`（`PaymentServiceImpl.java:216`）；交接码/接走码 4 位字符串保留前导 0。
- 统计字段：看板 VO 全部字段由 `StatisticsServiceImpl.java:127-235` COUNT/聚合生成，客户端传值 IGNORED。

---

## 三、未知字段处理机制（实测结论）

### 3.1 最终定性：**IGNORED（多传 JSON 字段被静默丢弃）**
证据链（05-cross-evidence.md X-02，经最小测试实测）：
1. `application.yml` 的 Jackson 配置仅含 `date-format`、`time-zone`、`default-property-inclusion: non_null`，未显式设置 `FAIL_ON_UNKNOWN_PROPERTIES`。
2. 全项目无 `WebMvcConfigurer` / `Jackson2ObjectMapperBuilderCustomizer` 全局定制器；DTO 上无 `@JsonIgnoreProperties`。
3. Spring Boot 3.2.5 默认关闭 `FAIL_ON_UNKNOWN_PROPERTIES`，HTTP 请求多传字段被静默丢弃。
4. 私有 `ObjectMapper`（`AgentSessionStoreImpl.java:33`）与 HTTP 请求链路隔离，其行为不代表全局策略。

### 3.2 六种变更场景分类

| 场景 | 实际行为 | 分类 | 依据 |
|---|---|---|---|
| 多传一个 JSON 字段 | 请求正常处理，未知字段被丢弃 | IGNORED | X-02 实测 |
| 已有字段传未知枚举值 | 有白名单的域 REJECTED；无白名单的字符串/int 域 STORED（可入库但业务卡死） | CONDITIONAL | 04-status.md、02-dto-other.md |
| 给已有字段传 null | 依注解而定：无校验则入库；逻辑删除/自动填充字段由框架覆盖 | CONDITIONAL | 01-entity.md:37-38 |
| 数据库增加新字段 | 写入依赖 Entity 是否映射；未映射 NOT NULL 列触发 1364（Keeper 案例） | CONDITIONAL | X-01 |
| Java Entity 增加新字段 | MyBatis-Plus 自动映射，无对应 DB 列时查询/插入报错 | CONDITIONAL | 01-entity.md:62-68 |
| DTO 增加新字段 | 若 Service 用 `BeanUtils.copyProperties` 全量拷贝且 DB 有同名列，可静默入库 | STORED（回归风险） | X-05 降级结论 |
| 数据库字段缺失/为 NULL | 依列 NULL 约束而定；NOT NULL 无默认列插入报错 | CONDITIONAL | X-01 |

### 3.3 映射方式
- Entity↔DTO：`BeanUtils.copyProperties` / `BeanUtil.copyProperties`（全量拷贝存在回归风险，但请求 DTO 不含 id/createdAt/status，不构成提权）；MapStruct 未发现使用；多数为手动 set。
- VO 组装：`StatisticsServiceImpl` 聚合、`UserServiceImpl.toUserVO`、`User.toVO`（管理端全量拷贝）。

---

## 四、状态体系说明（摘要）

完整 24 个状态域、流转关系、权限、前后端对照见 `DATA_MODEL_STATUS_DICTIONARY.md` 与 `.workbuddy-ai/audit/reports/04-status.md`。核心结论：
- **订单状态**：9 个合法值（OrderStatus），`MANUAL_TRANSITIONS` 仅允许 confirmed→received→in_progress 单步前进，禁止跳步/倒退/触碰资金态。
- **全项目 DB 无 CHECK**：所有状态字段为 varchar/tinyint/int，非法值可入库。
- **无白名单的不可信写入**：用户 status、实名 status、AI 会话 status（用户 status 经复核仅管理员可达、不构成提权，定为 P1）。
- **历史遗留**：`delivered` 仅出现在 DDL 注释，代码无赋值。
- **前后端不一致 5 处**：看护者状态三方语义分裂、订单筛选 tab 缺 3 值、工单分类两套映射、支付 `failed` 前端有后端无、通知类型 7 vs 5 值。

---

## 五、发现的问题与风险（分级清单）

> 仅列真实发现，不凑数；P0/P1 均经交叉验证复核。

### P0（数据错误 / 安全 / 核心业务故障）
1. **P0-1** `keeper_wsh.price_per_day_wsh`：权威 DDL `DECIMAL(10,2) NOT NULL` 无默认（complete_schema.sql:407），`Keeper.java` 全类未映射，`KeeperServiceImpl.java:239-250` 走 MyBatis-Plus `insert()` → 新建看护者触发 MySQL 1364。初始化脚本 `schema.sql:103-122` 反而无该列，两套环境行为不同。（01-entity.md:26，X-01 确证）
2. **P0-2** `UserVO.id_card_no_wsh` 身份证号全链路明文，前端 `ProfileAccountEdit.vue:267,131` 回填输入框（03-vo.md、05-cross-mapping-b.md，未改代码仅注释标注）。
3. **P0-3** 注册验证码 `captcha_wsh` 无条件明文下发（`Register.vue:248`），无环境开关（X-21 确证，比原报告更严重）。

### P1（业务异常 / 数据不一致）
1. **P1-1** 两套 DDL 严重漂移 36 处：长度、NULL、类型、唯一键（01-entity.md:27，X-09 确认）。
2. **P1-2** `Wallet.version_wsh` 标 `@Version` 但未注册 `OptimisticLockerInnerInterceptor`，乐观锁不生效（01-entity.md:28，X-10 确认）。
3. **P1-3** `Tip` 实体注解在 API 层失效（`@Valid` 作用于仅含 `@NotNull amount` 的 DTO），DB `varchar(200)` 比 Entity 500 更严（01-entity.md:29，X-11 确认）。
4. **P1-4** 全项目 110 处 `@RequestBody` 中 41 处缺 `@Valid`，Bean Validation 注解不生效（X-06 更正计数）。
5. **P1-5** 用户 status 无值域校验（`UpdateUserStatusRequestDTO`），可写任意整数绕过封禁语义；仅管理员可达，定 P1（X-04 降级）。
6. **P1-6** 看护者状态三方语义分裂：DB 注释 0=offline 与代码 0=待审核冲突，前端缺 5/6 映射（X-07 确认）。
7. **P1-7** `BusinessException(String)` 默认 code=500，参数非法误报服务端错误（X-08 确认）。
8. **P1-8** 管理端 `User.toVO` 用 BeanUtil 全量拷贝明文暴露 phone/email（User.java:109）；`KeeperVO.phone_wsh` 经公开 GET 下发（SecurityConfig.java:64）。
9. **P1-9** 提现状态硬编码无常量；未知非数字状态串触发 `NumberFormatException` → 500（02-dto-core.md、02-dto-other.md）。
10. **P1-10** `total_tips_wsh`（条数）被前端当金额展示；`payment_status_wsh="paid"` 缺前端映射；`KeeperVO` 5 字段在 toDTO 路径恒 null。

### P2（设计不一致 / 维护困难）
- 状态/类型字段全无 DB CHECK，仅靠应用判断。
- `Notification.type_wsh`、`AiReport.type_wsh` 的 DDL 注释与实体注释冲突。
- `mode_wsh` 文档写 amount、实现只认 set/add/subtract；注解与实现矛盾。
- 考勤 `location_source_wsh` 提交后既不落库也不被 Service 读取。
- 支付状态、工单分类前后端映射不一致（详见状态字典）。

### P3（注释缺失 / 命名不清）
- 4 个 `@TableField(exist=false)` 字段无 Entity 赋值点（`Merchant.distance_wsh` 等）。
- AI 会话状态字符串直写、大小写双轨、静默降级丢槽位。
- 部分后端字段前端未消费、文案中英混杂。

---

## 六、Entity ↔ 数据库字段差异

| 对比项 | 结论 |
|---|---|
| 字段名称 | 51 类全部通过 `@TableField` 显式映射，0 处不匹配 |
| 字段类型 | 0 处不匹配（LocalDate↔date / BigDecimal↔decimal / Long↔bigint 等） |
| NULL | 1 处关键不一致：keeper_wsh.price_per_day_wsh NOT NULL 无默认但 Java 未映射 |
| 长度 | 36 处 DDL 源之间漂移（operation_log、ai_config 等） |
| 默认值 | 状态/单位 DEFAULT 已由 V20261110_001 移除，须应用显式赋值 |
| 唯一约束 | Java 侧无对应注解，全部依赖 DDL |
| 枚举约束 | DB 无 CHECK；Java 侧常量类/枚举（仅 StatusCode、UserProfileAction 为 enum） |
| 自动填充 | `MyBatisPlusConfig` strictInsertFill/strictUpdateFill，字段已有值不覆盖 |

---

## 七、前后端字段差异
- 前端状态映射集中在 `frontend/src/constants/statusMaps.js` 及各 admin 视图内联映射，与后端常量存在 5 处不一致（见第四节）。
- 敏感字段：身份证号、手机号、邮箱、验证码明文下发（P0-2/P0-3、P1-8）。
- 后端返回但前端未处理字段、前端传递后端不接收字段详见 05-cross-mapping-b.md。
- 更正：`Dashboard.vue:309-311` 显示的是商家电话，非 `KeeperVO`（已修正 03 报告误归属）。

---

## 八、交付物清单
1. 代码注释：245 个 Java 文件的类注释与字段注释（已验证零业务改动、编译通过）。
2. 本报告：`DATA_MODEL_FIELD_AUDIT.md`。
3. 状态字典：`DATA_MODEL_STATUS_DICTIONARY.md`。
4. 字段明细附件：`.workbuddy-ai/audit/FIELD_TABLES_MERGED.md`（2227 条）。
5. 原始审计与交叉验证报告：`.workbuddy-ai/audit/reports/*.md`（8 份）。
