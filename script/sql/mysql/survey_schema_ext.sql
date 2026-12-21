-- ============================================================
-- 满意度调查管理平台 —— 业务增量表（全量）：系统级新增 34 张表 DDL + 索引（MySQL 8.x）
-- 依据：《满意度问卷系统设计》v1.6 §4.4（按域）/ §4.5（索引）
-- 规范：InnoDB / utf8mb4；标识符全小写 snake_case（表前缀 survey_）；
--       主键 bigint 雪花（无自增）；JSON/富文本用 longtext（应用层序列化，禁用数据库 JSON 函数）；无数据库外键；全字段中文注释
-- 脚本分类（共 3 类）：
--   1. 系统表（含初始化数据）：script/sql/ry_vue_5.X.sql、script/sql/ry_job.sql、script/sql/mysql/survey_init_data.sql
--   2. 业务增量表（全量）：survey_schema.sql（16 张基础表）、survey_schema_ext.sql（本脚本，34 张系统级新增表）；与系统表无重名表，合计 50 张 survey_* 业务表
--   3. 版本增量表：script/sql/update/（框架）、script/sql/mysql/update/（问卷业务，按版本号有序）
-- 说明：
--   1. 业务表统一带审计列 creator / create_time / updater / update_time；
--      日志/流水类表（delivery_log、defense_log、ticket_flow、ticket_source、open_call_log、webhook_log、push_log）按字段表仅保留自身时间列
--   2. §4.4.7 survey_event_rule 的 condition 列为 MySQL 保留字，此处命名 condition_json（避免使用反引号）
--   3. 执行顺序：ry_vue_5.X.sql → ry_job.sql（启用调度时）→ survey_schema.sql → survey_schema_ext.sql（本脚本）→ survey_init_data.sql
-- ============================================================
set names utf8mb4;

-- ------------------------------------------------------------
-- 4.4.1 审批流程配置
-- ------------------------------------------------------------
create table survey_approval_flow (
  id                    bigint       not null comment '主键ID',
  dept_id               bigint       comment '适用科室（为空=全院默认）',
  dept_name             varchar(200) comment '适用科室名称',
  level1_approver_type  tinyint      comment '1 角色（默认 dept_leader） 2 指定用户',
  level1_approver_value varchar(200) comment '角色 key 或用户 id 列表（JSON）',
  level2_approver_type  tinyint      comment '1 角色（默认 hospital_admin） 2 指定用户',
  level2_approver_value varchar(200) comment '同上',
  timeout_hours         int          default 24 comment '审批时限（小时）',
  remind_flag           tinyint      default 1 comment '超时提醒：1 开启 0 关闭',
  status                tinyint      default 0 comment '0 启用 1 停用 9 删除',
  creator               bigint comment '创建人ID',
  create_time           datetime comment '创建时间',
  updater               bigint comment '更新人ID',
  update_time           datetime comment '更新时间',
  constraint pk_survey_apflow primary key (id)
) engine=innodb default charset=utf8mb4 comment='审批流程设置（按科室）';

create unique index uk_survey_apflow_dept on survey_approval_flow (dept_id);

-- ------------------------------------------------------------
-- 4.4.2 投放域
-- ------------------------------------------------------------
create table survey_delivery (
  id                  bigint       not null comment '主键ID',
  survey_id           bigint       not null comment '问卷 id',
  version_id          bigint       not null comment '锁定版本 id（须为生效版本）',
  task_name           varchar(200) comment '任务名称',
  target_type         tinyint      comment '1 患者（对外） 2 员工（对内）',
  target_scope        longtext     comment 'JSON：{deptIds:[], tags:[], filters:[...], userIds?:[], customFields:{}}',
  channel_codes       varchar(200) comment '有序渠道：H5_QR,SMS,WECOM,...',
  period_type         tinyint      comment '1 长期 2 一次性 3 周期',
  cycle_type          tinyint      comment '1 周 2 月 3 季 4 年（周期）',
  start_time          datetime     comment '投放窗口起（可空=长期）',
  end_time            datetime     comment '投放窗口止（可空=长期）',
  sample_target       int          comment '目标回收量（回收量 >= 该值停止投放）',
  sample_max          int          comment '回收量上限（可选，<= 该值停止）',
  sample_min          int          comment '最低样本阈值（提示用）',
  anonymous_override  tinyint      default 0 comment '0 沿用问卷默认 1 完全匿名 2 半匿名 3 可追溯实名',
  trigger_type        tinyint      comment '1 立即手动 2 定时 3 条件 4 业务事件（触发规则生成）',
  trigger_time        datetime     comment '定时下发时间',
  trigger_condition   longtext     comment '条件 JSON（trigger_type=3）',
  rule_id             bigint       comment '来源触发规则（可空）',
  biz_type            tinyint      default 1 comment '1 正常投放 2 工单复测',
  source_ticket_id    bigint       comment '复测来源工单 id（biz_type=2 时必填）',
  status              tinyint      default 0 comment '0 草稿 1 待生效 2 投放中 3 已停止 4 已达标 5 已结束 9 已取消',
  answer_count        int          default 0 comment '已回收计数冗余（含无效；提交事件 + 定时对账维护）',
  valid_answer_count  int          default 0 comment '有效回收计数（valid_flag=1；样本达标默认按此计数）',
  reach_count         int          default 0 comment '触达人数冗余（可选）',
  creator             bigint comment '创建人ID',
  create_time         datetime comment '创建时间',
  updater             bigint comment '更新人ID',
  update_time         datetime comment '更新时间',
  constraint pk_survey_delivery primary key (id)
) engine=innodb default charset=utf8mb4 comment='投放任务';

create index idx_survey_dlv_sv     on survey_delivery (survey_id, version_id, status);
create index idx_survey_dlv_status on survey_delivery (status, start_time, end_time);
create index idx_survey_dlv_rule   on survey_delivery (rule_id);
create index idx_survey_dlv_ticket on survey_delivery (source_ticket_id);

create table survey_delivery_rule (
  id                   bigint       not null comment '主键ID',
  survey_id            bigint       not null comment '目标问卷 id',
  version_id           bigint       not null comment '目标版本 id',
  rule_name            varchar(200) comment '规则名称',
  trigger_event        varchar(64)  comment '触发事件（字典 survey_trigger_event）',
  trigger_condition    longtext     comment '触发条件 JSON（可空）',
  channel_order        varchar(200) comment '渠道顺序（多选、有序，失败自动切换下一个）',
  delay_hours          int          default 0 comment '触发延迟（小时）',
  dedup_interval_days  int          default 0 comment '去重间隔（天）',
  enabled              tinyint      default 1 comment '1 启用 0 停用',
  creator              bigint comment '创建人ID',
  create_time          datetime comment '创建时间',
  updater              bigint comment '更新人ID',
  update_time          datetime comment '更新时间',
  constraint pk_survey_delivery_rule primary key (id)
) engine=innodb default charset=utf8mb4 comment='投放触发规则';

create index idx_survey_drule_evt    on survey_delivery_rule (trigger_event, enabled);
create index idx_survey_drule_survey on survey_delivery_rule (survey_id, version_id);

create table survey_delivery_log (
  id              bigint        not null comment '主键ID',
  delivery_id     bigint        comment '关联投放任务（可空）',
  rule_id         bigint        comment '关联触发规则（可空）',
  batch_no        varchar(64)   comment '批次号（幂等）',
  channel_code    varchar(32)   comment '渠道：SMS/WECOM/OA_TODO/WECHAT_MP/ALIPAY/IN_APP...',
  action          varchar(32)   comment 'TODO / SMS / PUSH / TRIGGER / REMIND',
  target_count    int           default 0 comment '目标数',
  success_count   int           default 0 comment '成功数',
  fail_count      int           default 0 comment '失败数',
  status          tinyint       default 0 comment '0 处理中 1 成功 2 部分失败 3 失败',
  content_summary varchar(500)  comment '内容摘要（短信内容脱敏摘要）',
  dedup_key       varchar(200)  comment '触达去重键（规则+主体+渠道）',
  operator_id     bigint        comment '下发人 id',
  operator_name   varchar(100)  comment '下发人姓名',
  start_time      datetime      comment '开始时间',
  end_time        datetime      comment '结束时间',
  error_msg       varchar(1000) comment '失败摘要',
  create_time     datetime      comment '记录时间',
  constraint pk_survey_delivery_log primary key (id)
) engine=innodb default charset=utf8mb4 comment='触达日志（待办/短信/推送/触发）';

create index idx_survey_dlog_dlv   on survey_delivery_log (delivery_id, create_time);
create index idx_survey_dlog_batch on survey_delivery_log (batch_no);
create index idx_survey_dlog_dedup on survey_delivery_log (dedup_key, create_time);

create table survey_channel_bind (
  id           bigint       not null comment '主键ID',
  channel_code varchar(32)  comment '渠道编码（WECHAT_MP/SMS/WECOM/ALIPAY/H5/EMBED...）',
  survey_id    bigint       comment '承载问卷 id',
  version_id   bigint       comment '承载版本 id（替换问卷/版本即更新指针）',
  carry_form   varchar(64)  comment '承载形式（模板消息跳转 H5/短链/待办卡片/生活号/嵌入...）',
  embed_config longtext     comment '嵌入/对接配置 JSON（iframe/超链接/JS/容器高度/IP 白名单/固定嵌入地址）',
  status       tinyint      default 0 comment '0 启用 1 停用',
  sort_order   int          default 0 comment '排序',
  creator      bigint comment '创建人ID',
  create_time  datetime comment '创建时间',
  updater      bigint comment '更新人ID',
  update_time  datetime comment '更新时间',
  constraint pk_survey_channel_bind primary key (id)
) engine=innodb default charset=utf8mb4 comment='渠道承载配置';

create unique index uk_survey_chbind    on survey_channel_bind (channel_code, survey_id, version_id);
create index        idx_survey_chbind_ch on survey_channel_bind (channel_code, status);

create table survey_link (
  id             bigint       not null comment '主键ID',
  link_no        varchar(64)  not null comment '入口码/问卷编号（落地页 /app/survey/entry/{linkNo}）',
  survey_id      bigint       comment '指向的问卷 id',
  version_id     bigint       comment '指向的版本 id（系统对接"替换为当前问卷"只更新此指针）',
  delivery_id    bigint       comment '所属投放任务（可空=版本级通用入口）',
  link_type      tinyint      comment '1 移动端 2 电脑端 3 嵌入 4 系统对接 5 匿名签名短链',
  token          varchar(128) comment '访问令牌（随机）',
  sign           varchar(256) comment 'HMAC 签名（短链/校验）',
  expire_time    datetime     comment '有效期',
  access_control longtext     comment 'JSON：{ipWhitelist:[], password?:null, referer?:...}',
  channel_code   varchar(32)  comment '来源渠道（回收分布用；可空）',
  lang           tinyint      comment '链接指定语言枚举（可空=版本默认语言/用户偏好）:0简体中文 1繁体中文 2英文 3韩文 4日文',
  status         tinyint      default 0 comment '0 有效 1 失效 9 删除',
  creator        bigint comment '创建人ID',
  create_time    datetime comment '创建时间',
  updater        bigint comment '更新人ID',
  update_time    datetime comment '更新时间',
  constraint pk_survey_link primary key (id)
) engine=innodb default charset=utf8mb4 comment='投放链接/匿名短链/二维码源';

create unique index uk_survey_link_no  on survey_link (link_no);
create index        idx_survey_link_dlv on survey_link (delivery_id);
create index        idx_survey_link_sv  on survey_link (survey_id, version_id, status);

-- ------------------------------------------------------------
-- 4.4.3 回收/防刷扩展
-- ------------------------------------------------------------
create table survey_defense_log (
  id              bigint       not null comment '主键ID',
  survey_id       bigint       comment '问卷 id（可空）',
  version_id      bigint       comment '版本 id（可空）',
  link_no         varchar(64)  comment '入口码（可空）',
  source_ip_hash  varchar(64)  comment '来源 IP 哈希（不存明文）',
  device_hash     varchar(64)  comment '设备种子哈希（可空）',
  hit_policy      varchar(64)  comment '命中策略：IP_RATE / SUBJECT_RATE / daily_limit / total_limit / UNIQUE_REJECT / TOO_FAST / ACCESS_DENIED',
  action          varchar(16)  comment 'BLOCK 拦截 / PASS 放行',
  request_summary varchar(500) comment '请求摘要（不落答案内容/业务 id 明文）',
  create_time     datetime     comment '时间',
  constraint pk_survey_defense_log primary key (id)
) engine=innodb default charset=utf8mb4 comment='防御日志（保留期默认 90 天，定时分批清理）';

create index idx_survey_defense_t  on survey_defense_log (survey_id, create_time);
create index idx_survey_defense_ip on survey_defense_log (source_ip_hash, create_time);

-- ------------------------------------------------------------
-- 4.4.4 分析与报告域
-- ------------------------------------------------------------
create table survey_metric (
  id            bigint       not null comment '主键ID',
  metric_code   varchar(64)  not null comment '指标编码（唯一，如 PATIENT_SATISFACTION_OP）',
  metric_name   varchar(100) comment '指标名称（如"门诊综合口径"）',
  metric_type   tinyint      comment '1 满意度 2 回收量 3 有效率 4 整改办结 5 NPS（二期） 6 自定义',
  subject_scope tinyint      comment '1 患者 2 职工 3 通用',
  period_type   tinyint      comment '1 月 2 季 3 年 0 不限',
  survey_ids    varchar(500) comment '适用问卷（JSON 数组；空=全部）',
  version_no    int          default 1 comment '口径版本号（同一 metric_code 递增）',
  formula_expr  longtext     comment '公式表达式（+ - * / ( ) 与 [题目id]）',
  formula_items longtext     comment 'JSON：{items:[{questionId,surveyId,versionId,weight,normalize}]}',
  status        tinyint      default 0 comment '0 草稿 1 生效 2 停用 9 删除（同 code 至多 1 个生效）',
  creator       bigint comment '创建人ID',
  create_time   datetime comment '创建时间',
  updater       bigint comment '更新人ID',
  update_time   datetime comment '更新时间',
  constraint pk_survey_metric primary key (id)
) engine=innodb default charset=utf8mb4 comment='指标口径';

create index idx_survey_metric_code on survey_metric (metric_code, status);
create index idx_survey_metric_type on survey_metric (metric_type, subject_scope, status);

create table survey_ai_analysis (
  id             bigint       not null comment '主键ID',
  survey_id      bigint       comment '分析对象问卷 id（可空=全部问卷）',
  version_id     bigint       comment '分析对象版本 id（可空）',
  scope_type     tinyint      comment '范围：1 全院 2 科室',
  dept_id        bigint       comment '科室 id（scope_type=2）',
  period_type    tinyint      comment '期间类型：1 月 2 季 3 年',
  period         varchar(20)  comment '期间：2026-11 / 2026Q4 / 2026',
  status         tinyint      default 0 comment '0 生成中 1 完成 2 失败',
  sample_flag    tinyint      default 0 comment '1 示例结果（未接模型） 0 真实模型结果',
  result_json    longtext     comment '情感分布/主题聚类/归因/优先级/代表语句',
  report_file_id bigint       comment '生成的 PDF 报告（survey_file）',
  model_name     varchar(100) comment '模型标识',
  creator        bigint comment '创建人ID',
  create_time    datetime comment '创建时间',
  updater        bigint comment '更新人ID',
  update_time    datetime comment '更新时间',
  constraint pk_survey_ai_analysis primary key (id)
) engine=innodb default charset=utf8mb4 comment='AI 文本分析结果';

create table survey_dashboard (
  id                   bigint       not null comment '主键ID',
  board_name           varchar(200) comment '看板名称',
  status               tinyint      default 0 comment '0 禁用 1 启用 9 删除（新建默认禁用）',
  visible_roles        varchar(200) comment '可见角色（JSON）：dept_contact/dept_leader/hospital_admin/external',
  share_mode           tinyint      default 0 comment '0 未开启 1 免登录链接 2 口令访问',
  share_password_hash  varchar(128) comment '访问口令哈希（share_mode=2）',
  share_token          varchar(128) comment '分享令牌（重新生成即替换）',
  share_expire_time    datetime     comment '链接有效期（7/30/90 天）',
  share_scope          tinyint      comment '1 只读完整看板 2 仅汇总指标卡',
  external_enabled     tinyint      default 0 comment '是否允许外部人员访问',
  creator              bigint comment '创建人ID',
  create_time          datetime comment '创建时间',
  updater              bigint comment '更新人ID',
  update_time          datetime comment '更新时间',
  constraint pk_survey_dashboard primary key (id)
) engine=innodb default charset=utf8mb4 comment='BI 看板';

create table survey_dashboard_component (
  id               bigint        not null comment '主键ID',
  dashboard_id     bigint        not null comment '看板 id',
  component_type   tinyint       comment '1 图表 2 基础 3 嵌入（占位）',
  title            varchar(200)  comment '组件标题',
  layout_json      varchar(2000) comment '栅格位置/尺寸/排序',
  data_source_type tinyint       comment '1 问卷回收数据 2 院内业务数据 3 静态示例数据',
  data_binding     longtext      comment 'JSON：{dataObject, metric, dimension, timeRange, filters}',
  sort_order       int           default 0 comment '排序',
  status           tinyint       default 0 comment '0 正常 9 删除',
  creator          bigint comment '创建人ID',
  create_time      datetime comment '创建时间',
  updater          bigint comment '更新人ID',
  update_time      datetime comment '更新时间',
  constraint pk_survey_dashboard_component primary key (id)
) engine=innodb default charset=utf8mb4 comment='看板组件';

create index idx_survey_dash_comp on survey_dashboard_component (dashboard_id, sort_order);

create table survey_push_task (
  id            bigint       not null comment '主键ID',
  dashboard_id  bigint       not null comment '看板 id',
  channel_code  varchar(32)  comment '推送渠道（1 企业微信）',
  receive_scope varchar(200) comment '接收范围',
  cron          varchar(100) comment '定时表达式',
  next_run_time datetime     comment '下次执行时间',
  status        tinyint      default 0 comment '0 正常 1 停用',
  creator       bigint comment '创建人ID',
  create_time   datetime comment '创建时间',
  updater       bigint comment '更新人ID',
  update_time   datetime comment '更新时间',
  constraint pk_survey_push_task primary key (id)
) engine=innodb default charset=utf8mb4 comment='BI 定时推送任务';

create index idx_survey_push_task on survey_push_task (dashboard_id, status);

create table survey_push_log (
  id             bigint        not null comment '主键ID',
  task_id        bigint        comment '推送任务 id',
  dashboard_id   bigint        comment '看板 id',
  push_time      datetime      comment '推送时间',
  channel_code   varchar(32)   comment '推送渠道',
  receiver_count int           default 0 comment '接收人数',
  result         tinyint       comment '0 成功 1 失败',
  error_msg      varchar(1000) comment '失败摘要',
  constraint pk_survey_push_log primary key (id)
) engine=innodb default charset=utf8mb4 comment='BI 定时推送日志';

create index idx_survey_push_log on survey_push_log (task_id, push_time);

create table survey_journey (
  id          bigint       not null comment '主键ID',
  flow_name   varchar(200) comment '流程名称',
  owner_id    bigint       comment '负责人 id',
  admin_ids   longtext     comment '管理员 id 列表（JSON）',
  member_ids  longtext     comment '成员 id 列表（JSON）',
  status      tinyint      default 0 comment '状态（0 正常 1 停用）',
  creator     bigint comment '创建人ID',
  create_time datetime comment '创建时间',
  updater     bigint comment '更新人ID',
  update_time datetime comment '更新时间',
  constraint pk_survey_journey primary key (id)
) engine=innodb default charset=utf8mb4 comment='就诊全流程体验（旅程）流程';

create table survey_journey_node (
  id            bigint        not null comment '主键ID',
  journey_id    bigint        not null comment '旅程 id',
  stage_name    varchar(200)  comment '阶段名称',
  stage_order   int           default 0 comment '阶段排序',
  node_name     varchar(200)  comment '节点名称',
  node_order    int           default 0 comment '节点排序',
  scene_desc    varchar(1000) comment '场景描述',
  pain_point    varchar(1000) comment '痛点',
  opportunity   varchar(1000) comment '改进机会',
  user_expect   varchar(1000) comment '用户期望',
  formula_expr  longtext      comment '满意度公式表达式',
  formula_items longtext      comment '公式项 JSON',
  enabled       tinyint       default 1 comment '1 启用 0 停用',
  creator       bigint comment '创建人ID',
  create_time   datetime comment '创建时间',
  updater       bigint comment '更新人ID',
  update_time   datetime comment '更新时间',
  constraint pk_survey_journey_node primary key (id)
) engine=innodb default charset=utf8mb4 comment='旅程节点';

create index idx_survey_journey_node on survey_journey_node (journey_id, stage_order, node_order);

create table survey_import_batch (
  id           bigint       not null comment '主键ID',
  source_type  tinyint      comment '1 国考 2 深圳市考',
  period_type  tinyint      comment '1 月度 2 季度',
  data_period  varchar(20)  comment '数据期间',
  batch_no     varchar(64)  comment '批次号',
  item_count   int          default 0 comment '条目数',
  sample_count int          default 0 comment '样本量',
  file_name    varchar(500) comment '导入文件名',
  status       tinyint      default 0 comment '0 解析中 1 已导入 2 失败 3 已覆盖 9 删除',
  imported_by  bigint       comment '导入人 id',
  import_time  datetime     comment '导入时间',
  remarks      varchar(500) comment '备注',
  creator      bigint comment '创建人ID',
  create_time  datetime comment '创建时间',
  updater      bigint comment '更新人ID',
  update_time  datetime comment '更新时间',
  constraint pk_survey_import_batch primary key (id)
) engine=innodb default charset=utf8mb4 comment='外部数据导入批次';

create index idx_survey_import on survey_import_batch (source_type, period_type, data_period, status);

create table survey_import_item (
  id             bigint       not null comment '主键ID',
  batch_id       bigint       not null comment '导入批次 id',
  question_no    int          comment '题目序号',
  question_title varchar(500) comment '题目标题',
  sample_count   int          default 0 comment '样本量',
  satisfy_rate   decimal(6,2) comment '满意率',
  dissatisfy_rate decimal(6,2) comment '不满意率',
  creator        bigint comment '创建人ID',
  create_time    datetime comment '创建时间',
  updater        bigint comment '更新人ID',
  update_time    datetime comment '更新时间',
  constraint pk_survey_import_item primary key (id)
) engine=innodb default charset=utf8mb4 comment='外部数据导入明细';

create index idx_survey_import_item on survey_import_item (batch_id);

create table survey_report (
  id              bigint       not null comment '主键ID',
  report_name     varchar(200) comment '报告名称',
  analysis_type   tinyint      comment '1 患者 2 门诊 3 住院 4 职工 5 职能部门 6 医技部门',
  scope_type      tinyint      comment '1 全院 2 科室',
  scope_dept_id   bigint       comment '科室 id（scope_type=2）',
  scope_dept_name varchar(200) comment '科室名称',
  survey_id       bigint       comment '可选问卷（可空）',
  period_type     tinyint      comment '1 月报 2 季报 3 年报',
  period          varchar(20)  comment '2026-11、2026Q4、2026',
  status          tinyint      default 0 comment '0 生成中 1 已完成 2 失败',
  sample_flag     tinyint      default 0 comment '1 示例结果（未接模型） 0 真实模型',
  content         longtext     comment '报告内容（结构化 JSON/富文本）',
  manual_edited   tinyint      default 0 comment '1 人工修正过 0 否',
  file_id         bigint       comment 'PDF 文件（survey_file biz_type=4）',
  model_name      varchar(100) comment '模型标识',
  finished_time   datetime     comment '完成时间',
  creator         bigint comment '创建人ID',
  create_time     datetime comment '创建时间',
  updater         bigint comment '更新人ID',
  update_time     datetime comment '更新时间',
  constraint pk_survey_report primary key (id)
) engine=innodb default charset=utf8mb4 comment='AI 智能报告';

create index idx_survey_rpt_list   on survey_report (analysis_type, scope_type, period_type, create_time);
create index idx_survey_rpt_status on survey_report (status);

-- ------------------------------------------------------------
-- 4.4.5 运营域
-- ------------------------------------------------------------
create table survey_ticket (
  id                  bigint        not null comment '主键ID',
  ticket_no           varchar(64)   not null comment '工单号（唯一，业务编号）',
  ticket_type         tinyint       comment '1 整改工单 2 通知工单',
  title               varchar(200)  comment '工单标题',
  resp_dept_id        bigint        comment '责任科室 id',
  resp_dept_name      varchar(200)  comment '责任科室名称',
  due_date            datetime      comment '整改期限（SLA）',
  priority            tinyint       default 1 comment '1 一般 2 紧急',
  source_type         tinyint       comment '1 手工创建 2 旅程分析 3 AI 文本分析 4 差评答卷 5 AI 智能报告 6 复测未达标（复发工单） 7 系统通知（可选）；主来源，全量来源见 survey_ticket_source',
  source_ref_id       bigint        comment '来源引用（答卷/报告/分析/节点/原工单 id，可空）',
  source_desc         varchar(500)  comment '来源问题描述',
  requirement         longtext      comment '处理要求（整改要求与验收标准）',
  status              tinyint       default 0 comment '0 初始 1 整改中 2 闭环审批中 3 退回 4 已闭环 9 作废',
  processor_id        bigint        comment '处理人 id（默认责任科室接口人）',
  processor_name      varchar(100)  comment '处理人姓名',
  submitter_id        bigint        comment '创建/下发人 id',
  submitter_name      varchar(100)  comment '创建/下发人姓名',
  closed_time         datetime      comment '闭环时间',
  issue_tag           varchar(64)   comment '问题标签（合并判定/统计维度，来自触发规则/主题/手工）',
  source_count        int           default 1 comment '来源数量（主来源 1 + 合并来源数，与 survey_ticket_source 行数一致）',
  parent_ticket_id    bigint        comment '复发工单关联的原工单 id（复测未达标/复发）',
  overdue_flag        tinyint       default 0 comment '超期标记：1 未闭环且 now > due_date',
  escalated_flag      tinyint       default 0 comment '超期已升级院级管理员',
  escalate_time       datetime      comment '升级时间',
  recheck_flag        tinyint       default 0 comment '是否需复测：0 否 1 是',
  recheck_status      tinyint       default 0 comment '0 无需/未发起 1 待复测 2 已复测',
  recheck_delivery_id bigint        comment '复测投放任务 id（survey_delivery.biz_type=2）',
  recheck_result      tinyint       comment '1 达标 2 未达标',
  recheck_metric_json longtext      comment '复测对比指标（整改前/后期间、指标值、样本）',
  recheck_time        datetime      comment '复测完成时间',
  creator             bigint comment '创建人ID',
  create_time         datetime comment '创建时间',
  updater             bigint comment '更新人ID',
  update_time         datetime comment '更新时间',
  constraint pk_survey_ticket primary key (id)
) engine=innodb default charset=utf8mb4 comment='工单';

create unique index uk_survey_ticket_no      on survey_ticket (ticket_no);
create index        idx_survey_ticket_list   on survey_ticket (status, ticket_type, resp_dept_id);
create index        idx_survey_ticket_source on survey_ticket (source_type, source_ref_id);
create index        idx_survey_ticket_due    on survey_ticket (status, due_date);
create index        idx_survey_ticket_overdue on survey_ticket (status, overdue_flag, due_date);
create index        idx_survey_ticket_recheck on survey_ticket (recheck_status);
create index        idx_survey_ticket_parent  on survey_ticket (parent_ticket_id);

create table survey_ticket_flow (
  id          bigint        not null comment '主键ID',
  ticket_id   bigint        not null comment '工单 id',
  level_no    int           comment '审批层级（1 科室领导 2 院级管理员；非审批动作为空）',
  action      varchar(32)   comment 'CREATE / START_RECTIFY / SUBMIT_RECTIFY / APPROVE / REJECT / READ / CLOSE',
  actor_id    bigint        comment '操作人 id',
  actor_name  varchar(100)  comment '操作人姓名',
  actor_role  varchar(64)   comment '操作人角色',
  opinion     varchar(1000) comment '意见（驳回必填）',
  attachments longtext      comment '附件 JSON（fileId 列表）',
  create_time datetime      comment '时间',
  constraint pk_survey_ticket_flow primary key (id)
) engine=innodb default charset=utf8mb4 comment='工单流转/审批记录';

create index idx_survey_ticket_flow on survey_ticket_flow (ticket_id, create_time);

create table survey_ticket_source (
  id                bigint       not null comment '主键ID',
  ticket_id         bigint       not null comment '工单 id',
  source_type       tinyint      comment '1 手工 2 旅程 3 AI 文本 4 差评答卷 5 AI 报告 6 复测未达标 7 系统通知',
  source_ref_id     bigint       comment '来源引用（答卷/分析/节点/报告/原工单 id，可空）',
  source_desc       varchar(500) comment '来源问题描述',
  trigger_rule_code varchar(32)  comment '触发规则编码（R01...；手工为空）',
  dedup_key         varchar(200) comment '去重键 {rule_code}:{source_type}:{source_ref_id}（唯一，幂等/合并判重；复发工单 R06:6:{原工单id}:{复测delivery_id}）',
  merged            tinyint      default 0 comment '0 主来源 1 合并来源',
  create_time       datetime     comment '记录时间',
  constraint pk_survey_ticket_source primary key (id)
) engine=innodb default charset=utf8mb4 comment='工单来源明细 / 合并溯源';

create unique index uk_survey_ticket_source_dedup on survey_ticket_source (dedup_key);
create index        idx_survey_ticket_source_t   on survey_ticket_source (ticket_id, create_time);
create index        idx_survey_ticket_source_ref on survey_ticket_source (source_type, source_ref_id);

create table survey_ticket_trigger_rule (
  id                 bigint       not null comment '主键ID',
  rule_code          varchar(32)  not null comment '规则编码（R01 差评答卷 / R02 AI 文本 / R03 旅程节点 / R04 报告结论 / R06 系统通知...，唯一）',
  rule_name          varchar(200) comment '规则名称',
  trigger_source     tinyint      comment '触发源（对应 source_type：2/3/4/5/7）',
  condition_json     longtext     comment '阈值与条件配置：如 {questionIds:[], lowScore:2, promptScore:3, negativeRatio:0.3, minSamples:30, nodeScore:60, journeyId:null}',
  action_mode        tinyint      default 2 comment '1 自动建单 2 仅提示 3 关闭（默认 R01-R03 为 2，R04 仅人工）',
  ticket_type        tinyint      default 1 comment '1 整改工单 2 通知工单',
  priority           tinyint      default 1 comment '1 一般 2 紧急',
  due_days           int          default 7 comment '默认整改期限天数',
  resp_dept_strategy tinyint      default 1 comment '1 来源科室 2 问卷归属科室 3 指定科室（resp_dept_id）；缺省按 1->2 回退',
  resp_dept_id       bigint       comment '指定责任科室（可空）',
  enabled            tinyint      default 1 comment '1 启用 0 停用',
  creator            bigint comment '创建人ID',
  create_time        datetime comment '创建时间',
  updater            bigint comment '更新人ID',
  update_time        datetime comment '更新时间',
  constraint pk_survey_ticket_trigger_rule primary key (id)
) engine=innodb default charset=utf8mb4 comment='按需建单触发规则';

create unique index uk_survey_ticket_trule_code on survey_ticket_trigger_rule (rule_code);
create index        idx_survey_ticket_trule_src on survey_ticket_trigger_rule (trigger_source, enabled);

create table survey_praise (
  id               bigint       not null comment '主键ID',
  praise_type      tinyint      comment '1 感谢信 2 锦旗 3 退红包 4 口头表扬 5 线上表扬',
  source           tinyint      comment '1 线上归集 2 线下登记',
  source_detail    varchar(64)  comment '送花 / 感谢语 / 问卷开放题 / 线上感谢语 / 线下登记',
  target_dept_id   bigint       comment '表扬科室 id',
  target_dept_name varchar(200) comment '表扬科室名称',
  target_person    varchar(100) comment '表扬对象（人员/集体名称）',
  target_person_id bigint       comment '可关联员工档案（可空）',
  occur_time       datetime     comment '发生时间',
  content          longtext     comment '内容摘要（患者原话/事件经过）',
  attachments      longtext     comment '附件 JSON',
  ai_extracted     tinyint      default 0 comment '1 由 AI 识别预填 0 手工',
  creator          bigint       comment '归集人 id',
  create_time      datetime comment '创建时间',
  updater          bigint comment '更新人ID',
  update_time      datetime comment '更新时间',
  constraint pk_survey_praise primary key (id)
) engine=innodb default charset=utf8mb4 comment='表扬记录';

create index idx_survey_praise_type on survey_praise (praise_type, source, occur_time);
create index idx_survey_praise_dept on survey_praise (target_dept_id, occur_time);

-- ------------------------------------------------------------
-- 4.4.6 对象中心
-- ------------------------------------------------------------
create table survey_patient (
  id               bigint       not null comment '主键ID',
  patient_no       varchar(64)  comment '患者编号（对外展示）',
  name_masked      varchar(100) comment '姓名（脱敏展示）',
  phone_masked     varchar(32)  comment '手机号脱敏',
  phone_hash       varchar(64)  comment '手机号哈希（用于合并归集）',
  user_id          bigint       comment '关联系统用户（答卷 user_id 来源）',
  merge_key        varchar(128) comment '归集键：U:{userId} 或 P:{phoneHash}',
  source           tinyint      comment '1 答卷自动沉淀 2 手工录入',
  answer_count     int          default 0 comment '累计答卷数',
  last_answer_time datetime     comment '最近答卷时间',
  creator          bigint comment '创建人ID',
  create_time      datetime comment '创建时间',
  updater          bigint comment '更新人ID',
  update_time      datetime comment '更新时间',
  constraint pk_survey_patient primary key (id)
) engine=innodb default charset=utf8mb4 comment='患者档案（答卷自动沉淀）';

create unique index uk_survey_patient_merge on survey_patient (merge_key);
create index        idx_survey_patient_phone on survey_patient (phone_hash);

create table survey_contact_group (
  id          bigint       not null comment '主键ID',
  group_name  varchar(100) comment '分组名称（如"内科门诊"）',
  parent_id   bigint       comment '上级分组',
  ancestors   varchar(500) comment '祖级路径（RuoYi 树风格）',
  dept_id     bigint       comment '关联组织科室（可空）',
  sort_order  int          default 0 comment '排序',
  status      tinyint      default 0 comment '0 正常 1 停用 9 删除',
  creator     bigint comment '创建人ID',
  create_time datetime comment '创建时间',
  updater     bigint comment '更新人ID',
  update_time datetime comment '更新时间',
  constraint pk_survey_contact_group primary key (id)
) engine=innodb default charset=utf8mb4 comment='联系人组';

create table survey_contact (
  id            bigint       not null comment '主键ID',
  name          varchar(100) comment '姓名',
  phone         varchar(32)  comment '手机号（展示脱敏，存储按安全策略）',
  group_id      bigint       comment '联系人组 id',
  source        tinyint      comment '1 答卷自动沉淀 2 手工录入',
  patient_id    bigint       comment '关联患者档案（可空）',
  custom_fields longtext     comment '自定义字段值 JSON：{fieldId:value}',
  remark        varchar(500) comment '备注',
  status        tinyint      default 0 comment '0 正常 1 停用 9 删除',
  creator       bigint comment '创建人ID',
  create_time   datetime comment '创建时间',
  updater       bigint comment '更新人ID',
  update_time   datetime comment '更新时间',
  constraint pk_survey_contact primary key (id)
) engine=innodb default charset=utf8mb4 comment='联系人名单';

create index idx_survey_contact_group on survey_contact (group_id);
create index idx_survey_contact_phone on survey_contact (phone);

create table survey_contact_field (
  id          bigint       not null comment '主键ID',
  field_name  varchar(100) comment '字段名称',
  field_type  tinyint      comment '1 下拉单选 2 单行文本 3 日期 4 数字',
  options     longtext     comment '下拉选项 JSON（field_type=1）',
  required    tinyint      default 0 comment '是否必填',
  status      tinyint      default 0 comment '0 启用 1 停用 9 删除',
  sort_order  int          default 0 comment '排序',
  creator     bigint comment '创建人ID',
  create_time datetime comment '创建时间',
  updater     bigint comment '更新人ID',
  update_time datetime comment '更新时间',
  constraint pk_survey_contact_field primary key (id)
) engine=innodb default charset=utf8mb4 comment='自定义联系人字段';

create table survey_employee (
  id           bigint       not null comment '主键ID',
  emp_no       varchar(64)  not null comment '工号（唯一）',
  name         varchar(100) comment '姓名',
  dept_id      bigint       comment '科室 id',
  dept_name    varchar(200) comment '科室名称',
  post_name    varchar(100) comment '岗位',
  title        varchar(64)  comment '职称：正高/副高/中级/初级',
  phone        varchar(32)  comment '手机号（脱敏）',
  status       tinyint      default 0 comment '0 在职 1 调岗 2 离职（调岗/离职不纳入当期投放）',
  answer_count int          default 0 comment '答卷数（统计）',
  sync_time    datetime     comment '同步/导入时间',
  creator      bigint comment '创建人ID',
  create_time  datetime comment '创建时间',
  updater      bigint comment '更新人ID',
  update_time  datetime comment '更新时间',
  constraint pk_survey_employee primary key (id)
) engine=innodb default charset=utf8mb4 comment='员工档案';

create unique index uk_survey_employee_no   on survey_employee (emp_no);
create index        idx_survey_employee_dept on survey_employee (dept_id, status);

-- ------------------------------------------------------------
-- 4.4.7 集成与开放
-- ------------------------------------------------------------
create table survey_open_app (
  id                 bigint        not null comment '主键ID',
  app_name           varchar(200)  comment '应用名称',
  app_key            varchar(128)  not null comment 'AppKey（唯一）',
  app_secret         varchar(256)  comment 'AppSecret（加密）',
  ip_whitelist       varchar(1000) comment 'IP 白名单',
  rate_limit_per_min int           comment '每分钟限流',
  status             tinyint       default 0 comment '0 启用 1 停用 9 删除',
  expire_time        datetime      comment '过期时间',
  remarks            varchar(500)  comment '备注',
  creator            bigint comment '创建人ID',
  create_time        datetime comment '创建时间',
  updater            bigint comment '更新人ID',
  update_time        datetime comment '更新时间',
  constraint pk_survey_open_app primary key (id)
) engine=innodb default charset=utf8mb4 comment='开放平台应用';

create unique index uk_survey_open_app_key on survey_open_app (app_key);

create table survey_open_call_log (
  id              bigint        not null comment '主键ID',
  app_key         varchar(128)  comment 'AppKey',
  api_path        varchar(500)  comment '接口路径',
  method          varchar(16)   comment 'HTTP 方法',
  request_time    datetime      comment '请求时间',
  response_status int           comment '响应状态码',
  cost_ms         int           comment '耗时（毫秒）',
  client_ip       varchar(64)   comment '客户端 IP',
  req_summary     varchar(1000) comment '请求摘要',
  constraint pk_survey_open_call_log primary key (id)
) engine=innodb default charset=utf8mb4 comment='开放平台调用日志';

create index idx_survey_open_log on survey_open_call_log (app_key, request_time);

create table survey_event_rule (
  id            bigint       not null comment '主键ID',
  rule_name     varchar(200) comment '规则名称',
  event_code    varchar(64)  comment '事件编码（如 VISIT_END / DISCHARGE_SETTLE）',
  source_system varchar(64)  comment '来源系统',
  action_type   tinyint      comment '1 发起问卷 2 创建工单 3 推送 OA 闭环通知...',
  target_id     bigint       comment '目标 id（问卷/投放/模板）',
  condition_json longtext    comment '条件 JSON（原文档字段名 condition；condition 为 MySQL 保留字故改名）',
  enabled       tinyint      default 1 comment '1 启用 0 停用',
  creator       bigint comment '创建人ID',
  create_time   datetime comment '创建时间',
  updater       bigint comment '更新人ID',
  update_time   datetime comment '更新时间',
  constraint pk_survey_event_rule primary key (id)
) engine=innodb default charset=utf8mb4 comment='业务事件规则';

create index idx_survey_event_rule on survey_event_rule (event_code, enabled);

create table survey_webhook_config (
  id           bigint       not null comment '主键ID',
  callback_url varchar(500) comment '回调地址',
  sign_secret  varchar(256) comment '签名密钥（加密）',
  events       varchar(500) comment '订阅事件（如 survey.submit,ticket.closed,sample.reached）',
  enabled      tinyint      default 1 comment '1 启用 0 停用',
  creator      bigint comment '创建人ID',
  create_time  datetime comment '创建时间',
  updater      bigint comment '更新人ID',
  update_time  datetime comment '更新时间',
  constraint pk_survey_webhook_config primary key (id)
) engine=innodb default charset=utf8mb4 comment='Webhook 配置';

create table survey_webhook_log (
  id            bigint       not null comment '主键ID',
  event         varchar(64)  comment '事件',
  callback_url  varchar(500) comment '回调地址',
  response_code int          comment '响应码',
  cost_ms       int          comment '耗时（毫秒）',
  result        tinyint      comment '0 成功 1 失败',
  retry_count   int          default 0 comment '重试次数',
  create_time   datetime     comment '时间',
  constraint pk_survey_webhook_log primary key (id)
) engine=innodb default charset=utf8mb4 comment='Webhook 推送日志';

create index idx_survey_webhook_log_t on survey_webhook_log (event, create_time);

create table survey_event_outbox (
  id              bigint      not null comment '主键ID',
  event_type      varchar(64) comment '事件类型',
  aggregate_id    varchar(64) comment '聚合根 id',
  payload         longtext    comment '事件载荷 JSON',
  status          tinyint     default 0 comment '0 待发送 1 已发送 2 失败',
  retry_count     int         default 0 comment '重试次数',
  next_retry_time datetime    comment '下次重试时间',
  create_time     datetime    comment '创建时间',
  sent_time       datetime    comment '发送时间',
  constraint pk_survey_event_outbox primary key (id)
) engine=innodb default charset=utf8mb4 comment='事件 Outbox（可靠投递）';

create index idx_survey_outbox_status on survey_event_outbox (status, next_retry_time);
