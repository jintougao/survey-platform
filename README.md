# 满意度调查管理平台（survey-platform）

> 本项目围绕患者端、员工端、管理端登录认证、工作台、问卷管理、数据分析、AI 智能报告、运营驾驶舱、工单管理、表扬管理、调研对象中心、系统管理、集成与开放能力 13 个服务模块、98 项功能要求开展建设，构建“多渠道采集—多维度分析—智能化洞察—工单化整改—正向激励”的满意度管理闭环，并在合同签订之日起 6 个月内完成安装调试、交付使用，为医院国考支撑、等级评审和精细化管理提供稳定、安全、可持续演进的信息化支撑

## 项目简介

本仓库是**医院满意度调查管理平台**的后端工程，基于 [RuoYi-Vue-Plus](https://gitee.com/dromara/RuoYi-Vue-Plus) 5.x 模块化单体架构搭建（`server` 启动器 + `common/*` 通用组件 + `modules/*` 业务模块）。

系统面向医院满意度调查场景：管理员通过设计器创建题目、模板与问卷版本，经两级审批后投放至多渠道（H5 链接/二维码、微信公众号、短信、企业微信、支付宝、网页嵌入/系统对接），患者在端内作答回收，数据经多维分析与 AI 洞察后按需生成整改工单并跟踪闭环，辅以表扬管理与复测验证，形成完整的管理闭环。

## 功能概览

| 业务域 | 主要能力 |
|---|---|
| 问卷域 | 题目引擎（11 类基线题型 + 扩展题型插件）、题目库（最小题目内容表，可跨问卷/模板复用，写时复制保护旧问卷）、模板库（模板/模板版本/模板题目关系行）、问卷与版本（设计六步、版本快照、升版重审）、两级审批（提交/撤回/驳回/生效）、**显式逻辑规则**（跳题 / 选项关联 / 题目关联，随版本冻结，前端按规则执行、后端独立重算路径裁决） |
| 投放与回收域 | 投放任务 / 触发规则 / 渠道承载 / 投放链接与二维码 / 触达日志；作答落地页、三档匿名（完全匿名/半匿名/可追溯实名）与匿名池/实名池、有效性判定、唯一性策略与可覆盖提交、断点续答草稿、频控与防御日志 |
| 分析与洞察 | 多维统计、交叉分析、指标口径（满意度公式可版本化）、AI 文本分析、BI 自定义报表、就诊全流程体验（旅程）、运营驾驶舱、AI 智能报告（PDF）、外部数据导入（国考/深圳市考） |
| 运营域 | 工单管理（整改/通知、两级闭环审批、SLA 超期升级、来源去重合并、复测闭环）、表扬管理（线上/线下/送花） |
| 调研对象中心 | 患者档案、联系人 / 联系人组 / 自定义字段、员工档案 |
| 工作台与多端 | 管理端工作台、患者端 / 员工端 |
| 系统管理 | 组织/用户/角色/菜单/字典/参数/日志、登录认证（复用 RuoYi 底座） |
| 集成与开放 | 开放平台（AppKey + 签名 + 限流）、业务事件规则、Webhook/Outbox、外部系统适配器（HIS/企微/微信/短信/SSO/HR/OA）、AI 能力对接 |

## 核心业务流程（六阶段）

1. **创建题目** → 2. **配置模板** → 3. **设置问卷与版本**（设计六步，版本即快照）→ 4. **提交审批**（两级：科室领导 → 院级管理员）→ 5. **投放与作答回收** → 6. **数据分析与洞察**（工单整改闭环 / 表扬正向激励）。

关键设计原则：

- **版本即快照、审批是发布前置**：仅草稿/已驳回版本可编辑；提交审批后题目与逻辑规则一并冻结；生效版本修改须升版重审。
- **题目库共享、写时复制**：题目内容存于最小题目库表 `question`，问卷/模板版本以关系行（`survey_version_question` / `survey_template_version_question`）引用并持有卷内配置；模板复用复制关系行、共享题目内容；编辑被多处引用的题目内容自动新建题目行并仅重绑当前关系行，旧问卷与其它引用保持不变。
- **规则是数据、前端执行后端裁决**：跳题 / 选项关联 / 题目关联以规则行存储在版本上，前端按规则呈现并处理回改重置；提交时后端独立重算作答路径并裁决（不信任前端可见性状态），非法提交（未到达/隐藏题答案）直接拒绝。
- **匿名与可追溯并存**：三档匿名方式 + 匿名/实名回收池；匿名答卷仅存加盐匿名键，管理端不可反查身份。
- **外部依赖走 SPI + 开关 + 占位实现**：HIS、微信、短信、企微、OA、HR、SSO、LLM 等默认占位关闭，核心主链路不依赖外部系统可用。

## 技术栈

| 类别 | 选型 |
|---|---|
| 语言 / 运行时 | Java 17 |
| 框架 | Spring Boot 3.5.16、Undertow（Web 容器） |
| ORM / 数据访问 | MyBatis 3.5.19、MyBatis-Plus 3.5.16、dynamic-datasource 4.3.1、P6Spy |
| 数据库 | MySQL 8.x（InnoDB / utf8mb4，唯一目标库；DDL 脚本见 `script/sql/`） |
| 缓存 / 锁 | Caffeine（进程内缓存）、本地可重入锁（`@LocalLock`） |
| 认证鉴权 | Sa-Token 1.45.0 + RBAC（RuoYi-Vue-Plus 权限体系） |
| 任务调度 | SnailJob 1.10.0 |
| 工具库 | Hutool 5.8.43、MapStruct-Plus 1.5.0、Lombok、BouncyCastle |
| 文件与消息 | FastExcel 1.3.0（Excel 导入导出）、AWS S3 SDK（对象存储适配）、sms4j 3.3.5（短信） |
| 登录 / 定位 | JustAuth 1.16.7（第三方登录）、ip2region 3.3.7（离线 IP 定位） |
| 接口文档 | SpringDoc 2.8.17 |
| 监控 | Spring Boot Actuator（健康检查/指标端点） |
| 工程 | Maven 聚合工程（`local` / `dev`(默认) / `prod` 三套 profile） |

## 仓库结构

```
survey-platform
├── server                       # 唯一启动器（Spring Boot 入口 + application*.yml 配置）
├── common                       # 通用组件：common-bom / core / mybatis / cache / satoken / security /
│                                #   web / log / excel / oss / sms / social / tenant / doc / sse / ...
├── modules
│   ├── system                   # 系统管理模块（用户/角色/部门/字典/参数/日志等，RuoYi 底座）
│   ├── question-engine          # [规划] 题目引擎独立 Maven 模块：QuestionHandler SPI、规则引擎、
│   │                            #   LogicPathEngine 路径重算等（无状态、可复用）
│   └── survey                   # [规划] 业务模块（域优先包：survey / collect / analysis / operation /
│                                #   integration / workbench / support）
├── docs                         # 设计文档（见下节）
├── script                       # 部署与数据库脚本：docker / bin / sql（mysql、dm、oracle、postgres、sqlserver）
├── pom.xml                      # 聚合工程根 POM
└── LICENSE                      # MIT
```

> 说明：`modules/question-engine` 与 `modules/survey` 为设计文档给出的目标模块结构，具体设计与实施任务见 `docs/`；当前仓库已包含底座 `server`、`common/*` 与 `modules/system`。

## 设计文档

| 文档 | 版本 | 内容 |
|---|---|---|
| [docs/满意度问卷系统设计.md](docs/满意度问卷系统设计.md) | v1.8 | 系统级总体设计：13 个服务模块、端到端主流程与状态流转、数据域与新增表（50 张 `survey_*` 业务表）、接口分组与权限码、安全合规（PIPL）、多语言（题目库级译文 `survey_question_text` + int 语言枚举 + 完整性校验）、评分量表（选项量表计分 + 答卷得分快照）、答卷扩展（就诊科室/就诊类型/作答人满意度快照）、配置部署、验收要点（S01–S35） |
| [docs/问卷题目架构设计.md](docs/问卷题目架构设计.md) | v2.6 | 题目域详细设计（可编码规格）：11 类题型引擎、**题目库最小表 + 题目库级译文表 `survey_question_text` + 问卷/模板版本题目关系表 + 写时复制**、模板与问卷版本、审批、作答提交与唯一性策略、断点续答、频控、**显式逻辑规则（跳题/选项关联/题目关联）**、**多语言题目库级文本视图（译文跟题目走/lang 渲染/完整性校验）**、**评分量表（`rating_mode` 数值量表/选项量表、选项级 `score`、答卷得分快照）**、**答卷扩展（就诊科室/就诊类型/作答人满意度快照）**、表结构 DDL（16 张表）、接口契约、对象模型、验收用例（T01–T97） |
| [docs/问卷前端对接说明.md](docs/问卷前端对接说明.md) | — | 前端对接：管理端创建问卷与设计器（题目/逻辑规则配置校验，`questionId` = 版本题目关系行 id）、作答端预渲染题目 DOM、选项变化重算可见集与回改重置、草稿、提交前本地校验与错误处理（含可选就诊信息 `visitDeptId/visitDeptName/visitType`、服务端快照 `satisfactionScore`）、多语言语言切换（int 枚举码 `?lang=`，自动切换对应语言题目，不重置进度） |

## 快速开始

### 环境要求

- JDK 17+、Maven 3.9+
- MySQL 8.x（开发环境）；无需部署 Redis（缓存/会话/锁/限流均为进程内实现，仅支持单实例部署）

### 配置说明

- `server/src/main/resources/application.yml`：通用配置（默认端口 `8091`，`context-path: /survey`，验证码、日志、上传大小等）
- `server/src/main/resources/application-dev.yml` / `application-prod.yml`：数据源、短信、对象存储、SSO 等环境相关配置
- 运行环境：默认激活 `dev`，可通过环境变量 `SPRING_PROFILES_ACTIVE=prod` 或启动参数 `--spring.profiles.active=prod` 切换（`local` / `dev` / `prod`）

### 初始化与启动

```bash
# 1）初始化数据库（MySQL 8.x，共 3 类脚本：① 系统表[含初始化数据] ② 业务增量表[全量] ③ 版本增量表；全新环境按顺序执行）
#    a. 系统表：script/sql/ry_vue_5.X.sql（RuoYi 底座，仅建表 DDL，不含初始化数据；启用 SnailJob 调度时再执行 script/sql/ry_job.sql）
#    b. 业务增量表（全量）：script/sql/survey_schema.sql（50 张 survey_* 业务表全量 DDL：16 张题目/模板/问卷域基础表 + 34 张系统级新增表，与系统表无重复）
#    c. 初始化数据：script/sql/survey_init_data.sql（框架与问卷全部初始化数据的唯一来源：租户/部门/用户/岗位/角色/菜单权限/字典/参数/默认审批流/触发规则，须在 a、b 之后执行）
# 2）存量环境升级：仅按版本号顺序执行版本增量表（script/sql/update/），无需重跑全量脚本
# 3）构建
mvn clean package -DskipTests

# 4）启动（或在 IDE 直接运行 org.dromara.SurveyPlatformApplication）
java -jar server/target/server.jar
```

- 服务地址：`http://localhost:8091/survey`
- 接口文档：已启用 springdoc（`springdoc.api-docs.enabled=true`）
- 其他运行方式：`script/docker/` 提供 docker-compose 编排（MySQL/Nginx/MinIO 等）；`.run/` 提供 IDEA 运行配置

## 开发约定

- 题目引擎、包结构、表结构、接口路径与权限码以 `docs/` 两份设计文档为准；文档口径变更需同步修订记录。
- 本地个人配置（如 `.claude/settings.local.json`）已被 `.gitignore` 忽略，请勿提交环境凭据。
- 数据库脚本统一放入 `script/sql/`（对应数据库方言目录）。

## License

MIT（详见 [LICENSE](LICENSE)），基于 RuoYi-Vue-Plus 二次开发。
