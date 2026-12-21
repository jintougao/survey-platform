-- ============================================================
-- 满意度调查管理平台 —— 业务增量表（全量）：问卷域 16 张基础表 DDL（MySQL 8.x）
-- 依据：《问卷题目架构设计》v2.4 §3 + 《满意度问卷系统设计》v1.6 §4.3.2 增量列（已合并为最终表结构）
-- 规范：InnoDB / utf8mb4；标识符全小写 snake_case（表前缀 survey_）；雪花主键无自增；无数据库外键；全字段中文注释
-- 脚本分类（共 3 类）：
--   1. 系统表（含初始化数据）：script/sql/ry_vue_5.X.sql、script/sql/ry_job.sql、script/sql/mysql/survey_init_data.sql
--   2. 业务增量表（全量）：survey_schema.sql（本脚本，16 张基础表）、survey_schema_ext.sql（34 张系统级新增表）；与系统表无重名表
--   3. 版本增量表：script/sql/update/（框架）、script/sql/mysql/update/（问卷业务，按版本号有序）
-- 执行顺序：ry_vue_5.X.sql → ry_job.sql（启用调度时）→ survey_schema.sql（本脚本）→ survey_schema_ext.sql → survey_init_data.sql
-- ============================================================
set names utf8mb4;

create table survey_info (
  id                 bigint    not null comment '主键ID',
  title              varchar(200) not null comment '问卷标题（最新标题）',
  cover_image        varchar(500) comment '封面图URL',
  dept_id            bigint comment '归属机构ID（可选）',
  dept_name          varchar(200) comment '归属机构名称（可选）',
  status             tinyint     default 0 not null comment '0草稿 1待审批 2已发布 3已下线 9删除',
  active_version_id  bigint comment '当前生效版本ID',
  active_version_no  int comment '当前生效版本号',
  latest_version_no  int     default 0 not null comment '已创建的最大版本号',
  approval_required  tinyint     default 1 not null comment '必须审批：1是（默认） 0否（仅内部/测试）',
  approval_flow      longtext comment '审批流JSON：{"nodes":[{"level":1,"mode":"ANY|ALL","roleKey":"...","orgScope":"DEPT|GLOBAL"}]}',
  source_template_id bigint comment '来源模板ID，仅溯源，不参与业务逻辑',
  source_template_version_no int comment '来源模板版本号（只读）',
  sort_order         int     default 0 comment '排序号',
  remarks            varchar(500) comment '备注',
  creator            bigint comment '创建人ID',
  create_time        datetime comment '创建时间',
  updater            bigint comment '更新人ID',
  update_time        datetime comment '更新时间',
  survey_type    tinyint      comment '1门诊 2住院 3职工 4职能部门 5医技部门 6其他',
  belong_scope   tinyint      comment '1全院通用 2科室自建',
  del_time       datetime     comment '软删时间（进入回收站）',
  del_by         bigint       comment '软删操作人',
  constraint pk_survey primary key (id)
) engine=innodb default charset=utf8mb4 comment='满意度问卷主表';

create index idx_survey_dept   on survey_info (dept_id, status);
create index idx_survey_status on survey_info (status, sort_order);
create index idx_survey_tpl    on survey_info (source_template_id);

create table survey_version (
  id                   bigint    not null comment '主键ID',
  survey_id            bigint    not null comment '问卷ID',
  version_no           int     not null comment '版本号（递增，从1开始）',
  version_name         varchar(200) comment '版本备注名',
  title                varchar(200) not null comment '版本标题快照',
  description          longtext comment '问卷说明（富文本）',
  cover_image          varchar(500) comment '封面快照URL',
  status               tinyint     default 0 not null comment '0草稿 1待审批 2生效 3已驳回 4已被替代 5已下线 9删除',
  anonymous            tinyint     default 0 not null comment '1匿名作答 0实名作答',
  one_response         tinyint     default 1 not null comment '一人一次：1是 0否',
  limit_scope          tinyint     default 1 not null comment '1整问卷 2按版本 3按就诊批次(biz_key) 4按调查批次(batch_no)',
  answer_mode          tinyint     default 1 not null comment '1单次提交不可修改 2可覆盖(最后提交为准,按REVISION原地修订)',
  biz_key_type         tinyint     default 0 not null comment '0无 1门诊号 2住院号 3工号 4自定义',
  start_time           datetime comment '采集窗口开始时间',
  end_time             datetime comment '采集窗口结束时间',
  question_count       int     default 0 comment '题目数冗余',
  submit_count         int    default 0 comment '答卷数冗余',
  submit_approval_time datetime comment '最近提审时间',
  approved_time        datetime comment '生效时间',
  layout_json          longtext comment '画布布局JSON(前端协议,后端透明存储,上限见survey.layout.max-size-kb)',
  creator              bigint comment '创建人ID',
  create_time          datetime comment '创建时间',
  updater              bigint comment '更新人ID',
  update_time          datetime comment '更新时间',
  anonymity_level         tinyint       default 2 not null comment '1完全匿名 2半匿名 3可追溯实名（新建默认半匿名）',
  time_mode               tinyint       default 1 not null comment '1长期 2周期性 3一次性',
  start_mode              tinyint       default 1 not null comment '1审批通过后开始 2定时开始',
  cycle_type              tinyint       comment '1周 2月 3季 4年（time_mode=2）',
  after_submit_mode       tinyint       default 1 not null comment '1感谢语 2外链跳转 3医生表扬',
  thanks_text             varchar(1000) comment '结束页感谢语（支持换行）',
  redirect_url            varchar(500)  comment '外链地址（仅 http/https）',
  redirect_text           varchar(200)  comment '跳转按钮文案',
  redirect_delay_seconds  int           default 3 comment '跳转倒计时（秒）',
  allow_draft             tinyint       default 1 not null comment '允许断点续答',
  allow_view_after_submit tinyint       default 0 not null comment '允许提交后查看已填答案',
  modify_window           tinyint       comment '1关闭收集前 2三天 3一周 4一月 5无限制（answer_mode=2 时生效）',
  unique_fields           longtext      comment 'JSON:["outpatient_visit_no","outpatient_bill_no",...]',
  daily_limit             int           default 0 not null comment '每日提交上限（0=不限）',
  total_limit             int           default 0 not null comment '每人总答题上限（0=不限）',
  rate_limit_json         longtext      comment '版本级防刷参数（覆盖全局 survey.rate-limit.*）',
  min_duration_seconds    int           default 0 not null comment '最短合理时长（秒，0=不判定）',
  auto_dispatch           tinyint       default 0 not null comment '0不自动下发 1审批通过后立即 2定时/条件下发',
  dispatch_default_json   longtext      comment '投放默认配置预填（人群/渠道/周期/样本/匿名覆盖/触发方式）',
  default_lang         tinyint     default 0 not null comment '默认语言枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（SurveyLangEnum）',
  support_langs        varchar(200) comment '支持语言JSON整型数组:[0,1,2]（须含default_lang；创建/新增语言时该语言全部题目译文须完整，见《题目架构设计》§5.12）',
  constraint pk_survey_version primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷版本表（生效后不可变）';

create unique index uk_survey_ver  on survey_version (survey_id, version_no);
create index idx_survey_ver_status on survey_version (survey_id, status);

create table question (
  id              bigint       not null comment '主键ID（题目库题目ID）',
  question_type   tinyint      not null comment '0单选 1多选 2评分 3长文本 4下拉 5短文本 6多空填空 7矩阵 8级联 9排序 10文件上传',
  lang            tinyint      default 0 not null comment '题目语言类型枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（本行基础字段为源语言文案；其他语言译文见question_text）',
  question_title  varchar(500) not null comment '题目标题（源语言）',
  question_text   longtext comment '题干（富文本）',
  fill_hint       varchar(500) comment '填写提示（作答页输入引导/占位文案）',
  options         longtext comment '选择题选项JSON：[{"key":"A","label":"满意","score":5}];排序题存候选项;选项可带visibleRule做参数过滤',
  options_schema  longtext comment '复杂题型契约JSON(形状由各题型handler定义):评分{min,max,step,labels?};多空[{subKey,label,required,type,maxLength}];矩阵{rows,cols,mode};级联{levels,options,minDepth,requireFullPath};排序{allowPartial,minRanked};文件{minCount,maxCount,maxSizeMB,accept}',
  text_max_length int comment '文本/填空最大长度：长文本默认2000，短文本默认200',
  min_value       decimal(6,2) comment '评分题最小值（与options_schema同步，便于查询）',
  max_value       decimal(6,2) comment '评分题最大值（与options_schema同步，便于查询）',
  belong_scope    tinyint      default 1 not null comment '可见范围：1全院通用 2本科室私有（按归属科室可见）',
  dept_id         bigint comment '归属科室ID（belong_scope=2 时生效；空=全院）',
  dept_name       varchar(200) comment '归属科室名称（冗余快照）',
  enable          tinyint      default 0 not null comment '启用状态：0启用 1停用 9删除（停用/删除后不可被新引用，不影响既有引用）',
  creator         bigint comment '创建人ID',
  create_time     datetime comment '创建时间',
  updater         bigint comment '更新人ID',
  update_time     datetime comment '更新时间',
  constraint pk_question primary key (id)
) engine=innodb default charset=utf8mb4 comment='题目库表';

create index idx_q_scope on question (belong_scope, dept_id, enable);
create index idx_q_type  on question (question_type, enable);

create table question_text (
  id               bigint      not null comment '主键ID',
  question_id      bigint      not null comment '题目库题目ID（question.id）',
  lang             tinyint     not null comment '语言类型枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（SurveyLangEnum）',
  field            varchar(50) not null comment '翻译字段:question_title题目标题/question_text题干/fill_hint填写提示/label选项文案/schema_label题型契约内文案',
  option_key       varchar(50) default '' not null comment '字段定位键:field=label时为选项key;field=schema_label时为options_schema内文案键(评分labels键/子题subKey/矩阵rowKey或colKey);其余字段为空串',
  text             longtext    comment '翻译文本（富文本HTML照常XSS白名单过滤）',
  translate_status tinyint     default 2 not null comment '翻译状态:0待翻译 1机器初稿 2人工确认(默认2;仅2且text非空有效)',
  creator          bigint      comment '创建人ID',
  create_time      datetime    comment '创建时间',
  updater          bigint      comment '更新人ID',
  update_time      datetime    comment '更新时间',
  constraint pk_question_text primary key (id)
) engine=innodb default charset=utf8mb4 comment='题目库多语言翻译表(题目库级,译文跟题目走,被所有引用该题的问卷与模板共享;新建题目行COW时随题目整行复制)';

create unique index uk_qtext  on question_text (question_id, lang, field, option_key);
create index idx_qtext_q  on question_text (question_id, lang);

create table survey_version_question (
  id             bigint       not null comment '主键ID（版本题目ID；答卷明细/逻辑规则/翻译/附件均引用本ID）',
  survey_id      bigint       not null comment '问卷ID',
  version_id     bigint       not null comment '问卷版本ID',
  version_no     int          not null comment '版本号冗余',
  question_id    bigint       not null comment '题目库题目ID（question.id；共享不可变题目内容）',
  question_no    int          not null comment '卷内序号（应用层校验唯一；逻辑规则/规则表达式引用）',
  question_code  varchar(32)  comment '题目码号（如 Q-01，仅展示/导出/逻辑可视化）',
  required       tinyint      default 1 not null comment '是否必答：1是 0否（规则required可在求值期覆盖）',
  rule_json      longtext     comment '条件规则JSON:{visible?:Condition,required?:Condition};Condition={op:AND|OR,conditions:[...]}或{field,op,value}',
  logic_flag     tinyint      default 0 not null comment '是否配置逻辑:1是 0否(保存/删除逻辑规则时同步维护)',
  reminder_text  varchar(500) comment '温馨提醒文案（提交前统一提醒）',
  related_depts  longtext     comment '关联科室 JSON:[{deptId,deptName}]',
  dept_id        bigint       comment '卷内归属部门ID（可选，随行快照）',
  dept_name      varchar(200) comment '卷内归属部门名称（可选，随行快照）',
  sort_order     int          default 0 comment '排序号',
  enable         tinyint      default 0 not null comment '启用状态：0启用 1停用 9删除',
  creator        bigint comment '创建人ID',
  create_time    datetime comment '创建时间',
  updater        bigint comment '更新人ID',
  update_time    datetime comment '更新时间',
  constraint pk_survey_version_question primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷版本题目关系表（版本内题目引用与卷内配置；生效版本不可变）';

create index idx_survey_vq_ver    on survey_version_question (version_id, sort_order);
create index idx_survey_vq_survey on survey_version_question (survey_id, version_id);
create index idx_survey_vq_q      on survey_version_question (question_id);
create index idx_survey_vq_dept   on survey_version_question (dept_id);

create table survey_logic_rule (
  id                 bigint   not null comment '主键ID',
  survey_id          bigint   not null comment '问卷ID',
  version_id         bigint   not null comment '版本ID（规则随版本冻结）',
  version_no         int    not null comment '版本号',
  rule_type          tinyint    not null comment '1跳题 2选项关联 3题目关联',
  rule_name          varchar(200) comment '规则名称/说明（展示、导出Word用）',
  src_question_id    bigint   not null comment '源题目ID（版本题目ID，survey_version_question.id；须为选择型0/1/4）',
  src_question_no    int    not null comment '源题目序号（冗余，便于排序与校验）',
  src_option_keys    longtext comment '触发选项JSON数组:["A","B"];跳题/题目关联必填;选项关联为空=源题全部已选项;不建索引(冲突校验按version_id+src_question_id加载内存比对)',
  target_question_id bigint comment '目标题目ID（版本题目ID，survey_version_question.id）；跳题“直接结束问卷”时为空',
  target_question_no int comment '目标题目序号；跳题“直接结束问卷”时为空',
  jump_end_flag      tinyint    default 0 not null comment '仅rule_type=1:1直接结束问卷 0否',
  creator            bigint comment '创建人ID',
  create_time        datetime comment '创建时间',
  updater            bigint comment '更新人ID',
  update_time        datetime comment '更新时间',
  constraint pk_survey_logic_rule primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷逻辑规则表(版本维度,随版本冻结):跳题/选项关联/题目关联';

create index idx_survey_lr_ver on survey_logic_rule (version_id, rule_type);
create index idx_survey_lr_src on survey_logic_rule (version_id, src_question_id);
create index idx_survey_lr_tgt on survey_logic_rule (version_id, target_question_id);

create table survey_approval (
  id               bigint    not null comment '主键ID',
  survey_id        bigint    not null comment '问卷ID',
  version_id       bigint    not null comment '版本ID',
  version_no       int     not null comment '版本号快照',
  title            varchar(200) not null comment '问卷标题快照',
  status           tinyint     default 0 not null comment '0审批中 1已通过 2已驳回 3已撤销',
  flow_snapshot    longtext          not null comment '审批流JSON快照',
  current_level    int     default 1 not null comment '当前审批层级',
  total_levels     int     not null comment '总审批层级数',
  org_id           bigint comment '提交人机构ID（快照）',
  org_name         varchar(200) comment '提交人机构名称（快照）',
  submitter_id     bigint    not null comment '提交人ID',
  submitter_name   varchar(100) comment '提交人姓名',
  submit_note      varchar(1000) comment '提交说明（本次提审说明，可空）',
  submit_seq       int     not null comment '版本内提审轮次（从1开始；驳回/撤回后重提递增）',
  submit_time      datetime     not null comment '提交时间',
  finish_time      datetime comment '结束时间',
  create_time      datetime comment '创建时间',
  constraint pk_survey_approval primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷版本审批实例（一次提审一条）';

create index idx_survey_appr_ver  on survey_approval (survey_id, version_id, submit_seq);
create index idx_survey_appr_time on survey_approval (status, submit_time);

create table survey_approval_task (
  id               bigint    not null comment '主键ID',
  approval_id      bigint    not null comment '审批实例ID',
  level_no         int     not null comment '审批层级号',
  task_mode        tinyint     not null comment '1或签(任一通过) 2会签(全部通过)',
  required_role_key varchar(100) not null comment '要求角色标识',
  org_scope        tinyint     default 1 not null comment '机构范围：1机构 2全局',
  org_id           bigint comment '机构ID（快照）',
  org_name         varchar(200) comment '机构名称（快照）',
  assignee_id      bigint comment '处理人ID（会签为指定人；或签为空、首个通过者填入）',
  assignee_name    varchar(100) comment '处理人姓名（会签为指定人；或签为空、首个通过者填入）',
  status           tinyint     default 0 not null comment '0待处理 1已通过 2已驳回 3已失效',
  act_time         datetime comment '处理时间',
  comment_         varchar(2000) comment '审批意见（保留字列，实体需@TableField("comment_")）',
  create_time      datetime comment '创建时间',
  constraint pk_survey_approval_task primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷审批任务记录表（层级内的或签/会签任务）';

create index idx_survey_task_appr on survey_approval_task (approval_id, level_no, status);
create index idx_survey_task_user on survey_approval_task (assignee_id, status);
create index idx_survey_task_role on survey_approval_task (org_id, required_role_key, status);

create table survey_answer (
  id               bigint    not null comment '主键ID',
  survey_id        bigint    not null comment '问卷ID',
  version_id       bigint    not null comment '版本ID',
  version_no       int     not null comment '版本号冗余',
  user_id          bigint comment '实名用户ID（匿名模式为空）',
  user_name        varchar(100) comment '姓名（匿名模式为空）',
  dept_id          bigint comment '作答人部门ID（匿名模式强制为空）',
  dept_name        varchar(200) comment '作答人部门名称（匿名模式强制为空）',
  anon_key         varchar(64) comment '匿名键：GLOBAL=HMAC(salt,userId)；PER_SURVEY=HMAC(salt,surveyId:userId)',
  unique_key       varchar(200) comment '唯一键：NULL不限；见 §5.5 格式；软删/作废不释放',
  biz_key          varchar(100) comment '业务标识值(就诊号/工号等)，展示与导出脱敏、不入日志；类型取所属版本survey_version.biz_key_type',
  biz_serial       varchar(64) comment '流水号，同一业务标识下区分多次就诊/多份',
  batch_no         varchar(64) comment '调查批次号，limit_scope=4 唯一维度',
  revision         int    default 1 not null comment '提交修订号：默认1；可覆盖提交原地修订+1，以最后一次为准',
  status           tinyint     default 1 not null comment '答卷状态：1有效 2作废（软删用enable=9）',
  submit_time      datetime     not null comment '提交时间',
  duration_seconds int comment '作答耗时（秒，参考）',
  logic_path_json  longtext comment '后端逻辑路径重算快照:{reachedNos,skippedNos,hiddenNos};供分支分析/统计下钻;前端answerPath仅参考不落库',
  client_ip        varchar(64) comment '客户端IP（仅安全审计/频控；页面/导出脱敏）',
  create_time      datetime comment '创建时间',
  enable           tinyint     default 0 not null comment '启用状态：0正常 9删除',
  delivery_id      bigint      comment '投放任务（无投放上下文为空）',
  channel_code     varchar(32) comment '回收渠道：H5_QR/H5_LINK/EMBED/SYSTEM_EMBED/WECHAT_MP/SMS/WECOM/OA_TODO...',
  anonymity_level  tinyint     comment '提交时的匿名档快照',
  pool             tinyint     comment '1匿名池 2实名池',
  valid_flag       tinyint     default 1 not null comment '1有效 0无效',
  invalid_reason   varchar(32) comment 'TOO_FAST / REQUIRED_MISSING',
  device_hash      varchar(64) comment '设备种子哈希（仅去重/频控，不存明文）',
  process_flag     tinyint     default 0 not null comment '0未处理 1已标记处理',
  processor_id     bigint comment '处理人ID',
  process_time     datetime comment '处理时间',
  submit_lang      tinyint comment '提交时语言枚举:0简体中文 1繁体中文 2英文 3韩文 4日文(仅分析用,不影响答案存储;缺省/非法值按服务端解析的currentLang->default_lang兜底)',
  constraint pk_survey_answer primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷答卷头表（实名或匿名）';

create unique index uk_survey_answer_key on survey_answer (unique_key);
create index idx_survey_ans_survey on survey_answer (survey_id, version_id, submit_time);
create index idx_survey_ans_user   on survey_answer (user_id, survey_id);
create index idx_survey_ans_anon   on survey_answer (anon_key);
create index idx_survey_ans_dept   on survey_answer (dept_id);
create index idx_survey_ans_biz    on survey_answer (survey_id, biz_key);
create index idx_survey_ans_batch  on survey_answer (survey_id, batch_no);

create table survey_answer_detail (
  id             bigint    not null comment '主键ID',
  answer_id      bigint    not null comment '答卷头ID',
  question_id    bigint    not null comment '版本题目ID（survey_version_question.id；问卷/版本/题目序号/题型由question_id关联取得，不冗余存储）',
  answer_options varchar(1000) comment '选项键升序逗号串（题型0/1/4）',
  answer_text    longtext comment '文本/填空答案',
  rating_value   decimal(6,2) comment '评分值（题型2）',
  answer_json    longtext comment '结构化答案:多空[{subKey,value}];矩阵[{rowKey,values}];级联{path:[...]};排序{order:[...]};文件[{fileId,fileName,size,sha256}];不建索引、不支持结构化检索',
  constraint pk_survey_answer_detail primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷答卷逐题明细';

create unique index uk_survey_ans_d  on survey_answer_detail (answer_id, question_id);
create index idx_survey_ans_d_q on survey_answer_detail (question_id);

create table survey_template (
  id                 bigint    not null comment '主键ID',
  name               varchar(200) not null comment '模板名称',
  category           varchar(64) comment '模板分类（建议接入字典survey_template_category）',
  tags               varchar(500) comment '标签JSON数组:["门诊","满意度"]（多标签筛选）',
  description        longtext comment '填写说明（模板描述/使用说明，模板库展示）',
  question_count     int       default 0 not null comment '题目数冗余（列表展示/筛选：当前启用版本题目数，未启用取最新版本；题目保存/版本启用时刷新）',
  dept_id            bigint comment '归属机构ID（可选）',
  dept_name          varchar(200) comment '归属机构名称（可选）',
  is_public          tinyint     default 0 not null comment '是否公共：1公共（全机构可见） 0私有（仅归属机构/创建人）',
  status             tinyint     default 0 not null comment '0草稿 1启用 2停用 9删除',
  active_version_id  bigint comment '当前启用版本ID',
  active_version_no  int comment '当前启用版本号',
  latest_version_no  int     default 0 not null comment '已创建最大版本号',
  sort_order         int     default 0 comment '排序号',
  creator            bigint comment '创建人ID',
  create_time        datetime comment '创建时间',
  updater            bigint comment '更新人ID',
  update_time        datetime comment '更新时间',
  constraint pk_survey_template primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷模板主表（不走审批，仅启停用）';

create index idx_survey_tpl_status on survey_template (status, category);
create index idx_survey_tpl_dept   on survey_template (dept_id);
create index idx_survey_tpl_pub    on survey_template (is_public, status);

create table survey_template_version (
  id             bigint    not null comment '主键ID',
  template_id    bigint    not null comment '模板ID',
  version_no     int     not null comment '版本号（递增）',
  version_name   varchar(200) comment '版本备注名',
  title          varchar(200) not null comment '模板标题快照',
  anonymous      tinyint     default 0 not null comment '默认匿名设置：1匿名 0实名（选用模板时作为问卷默认值）',
  one_response   tinyint     default 1 not null comment '默认一人一次设置：1是 0否',
  limit_scope    tinyint     default 1 not null comment '默认限制范围：1整问卷 2按版本 3按就诊批次 4按调查批次',
  answer_mode    tinyint     default 1 not null comment '1单次提交 2可覆盖(默认作答设置)',
  biz_key_type   tinyint     default 0 not null comment '0无 1门诊号 2住院号 3工号 4自定义',
  layout_json    longtext comment '布局JSON（画布，前端资产，后端透明存储）',
  status         tinyint     default 0 not null comment '0草稿 1启用 2停用(含被替代) 9删除',
  creator        bigint comment '创建人ID',
  create_time    datetime comment '创建时间',
  updater        bigint comment '更新人ID',
  update_time    datetime comment '更新时间',
  constraint pk_survey_template_version primary key (id)
) engine=innodb default charset=utf8mb4 comment='模板版本表（模板内容快照与默认作答设置）';

create unique index uk_survey_tpl_ver on survey_template_version (template_id, version_no);
create index idx_survey_tpl_ver_st on survey_template_version (template_id, status);

create table survey_template_version_question (
  id             bigint       not null comment '主键ID（模板题目ID）',
  template_id    bigint       not null comment '模板ID',
  version_id     bigint       not null comment '模板版本ID',
  version_no     int          not null comment '版本号冗余',
  question_id    bigint       not null comment '题目库题目ID（question.id；共享不可变题目内容）',
  question_no    int          not null comment '模板内序号（应用层校验唯一）',
  question_code  varchar(32)  comment '题目码号（如 Q-01，仅展示/导出）',
  required       tinyint      default 1 not null comment '是否必答：1是 0否',
  rule_json      longtext     comment '条件规则JSON（同survey_version_question.rule_json）',
  logic_flag     tinyint      default 0 not null comment '是否配置逻辑:1是 0否（模板本期不配置逻辑规则，预留字段保持结构一致）',
  reminder_text  varchar(500) comment '温馨提醒文案（提交前统一提醒）',
  related_depts  longtext     comment '关联科室 JSON:[{deptId,deptName}]',
  dept_id        bigint       comment '归属部门ID（可选，随行快照）',
  dept_name      varchar(200) comment '归属部门名称（可选，随行快照）',
  sort_order     int          default 0 comment '排序号',
  enable         tinyint      default 0 not null comment '启用状态：0启用 1停用 9删除',
  creator        bigint comment '创建人ID',
  create_time    datetime comment '创建时间',
  updater        bigint comment '更新人ID',
  update_time    datetime comment '更新时间',
  constraint pk_survey_template_version_question primary key (id)
) engine=innodb default charset=utf8mb4 comment='模板版本题目关系表（模板内题目引用与卷内配置；共享题目库内容）';

create index idx_survey_tvq_ver  on survey_template_version_question (version_id, sort_order);
create index idx_survey_tvq_tpl  on survey_template_version_question (template_id, version_id);
create index idx_survey_tvq_q    on survey_template_version_question (question_id);
create index idx_survey_tvq_dept on survey_template_version_question (dept_id);

create table survey_answer_draft (
  id           bigint    not null comment '主键ID',
  survey_id    bigint    not null comment '问卷ID',
  version_id   bigint    not null comment '版本ID（草稿只对当前生效版本有效）',
  draft_key    varchar(200) not null comment '唯一键:S:{surveyId}:V:{versionId}:U:{userId}|A:{anonKey}',
  user_id      bigint comment '实名用户ID（匿名时为空）',
  anon_key     varchar(64) comment '匿名键（匿名时填；不返回管理端）',
  answers_json longtext comment '草稿答案JSON(与提交answers同构,允许部分答案)',
  client_ip    varchar(64) comment '客户端IP（仅审计/限频）',
  save_count   int    default 1 not null comment '保存次数（参考）',
  expire_time  datetime     not null comment '过期时间（最近保存时间+survey.draft.expire-hours）',
  create_time  datetime comment '创建时间',
  update_time  datetime comment '最近保存时间',
  constraint pk_survey_answer_draft primary key (id)
) engine=innodb default charset=utf8mb4 comment='服务端作答草稿表（断点续答，按版本+主体唯一）';

create unique index uk_survey_draft_key on survey_answer_draft (draft_key);
create index idx_survey_draft_exp on survey_answer_draft (expire_time);

create table survey_file (
  id                bigint    not null comment '主键ID（对外即fileId）',
  survey_id         bigint    not null comment '问卷ID',
  version_id        bigint    not null comment '版本ID',
  question_id       bigint    not null comment '版本题目ID（survey_version_question.id；文件上传题）',
  answer_id         bigint comment '绑定答卷ID（空=临时文件）',
  file_name         varchar(255) not null comment '原始文件名（去除路径分隔符）',
  file_size         bigint    not null comment '文件大小（字节）',
  ext               varchar(20) comment '小写扩展名',
  mime_type         varchar(100) comment '内容类型',
  object_key        varchar(500) not null comment '对象存储Key(私有桶),不存公网URL',
  sha256            varchar(64) comment '内容摘要SHA-256（完整性/去重参考）',
  uploader_id       bigint comment '实名上传人ID（匿名模式为空）',
  uploader_anon_key varchar(64) comment '匿名上传者键（匿名模式）',
  status            tinyint     default 0 not null comment '0临时 1已绑定 9已删除',
  create_time       datetime comment '上传时间',
  update_time       datetime comment '绑定/状态变更时间',
  biz_type tinyint default 1 comment '1题目附件 2工单附件 3表扬附件 4报告PDF 5导入文件 6外观素材',
  biz_id   bigint  comment '关联业务主键（工单ID/表扬ID/报告ID/批次ID等）',
  constraint pk_survey_file primary key (id)
) engine=innodb default charset=utf8mb4 comment='题目附件表(文件上传题,对象存储元数据)';

create index idx_survey_file_q on survey_file (question_id, status);
create index idx_survey_file_a on survey_file (answer_id);
create index idx_survey_file_t on survey_file (status, create_time);

-- ------------------------------------------------------------
-- 多语言翻译表（v1.6 / v2.4；版本维度文案，随版本冻结；人工确认后生效，仅translate_status=2且text非空下发C端）
-- 题目题干/标题/选项/提示等译文已迁至题目库级 question_text（随题目走，被所有引用该题的问卷与模板共享）
-- ------------------------------------------------------------
create table survey_text (
  id          bigint       not null comment '主键ID',
  survey_id   bigint       not null comment '问卷id(冗余,便于按问卷批量导出)',
  version_id  bigint       not null comment '版本id(翻译随版本冻结)',
  biz_type    tinyint      not null comment '1问卷标题 2问卷说明 6提示语(版本题目reminder_text) 7按钮/界面文案 8结束页文案(题目题干/标题/选项译文在question_text,接口层统一映射bizType=3/4/5)',
  biz_id      bigint       not null comment '业务对象id:biz_type=1/2为问卷id;biz_type=6为版本题目id(survey_version_question.id);biz_type=7/8为版本id',
  option_key  varchar(50)  comment '选项key(本表收窄后非选项文本,统一为空)',
  field       varchar(50)  not null comment '字段名:title/description/reminder_text/submit/prev/next/progress/anonymous_tip/thanks_text/redirect_text...',
  lang        tinyint      not null comment '语言类型枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（SurveyLangEnum）',
  text        longtext     comment '翻译文本(富文本HTML照常XSS白名单过滤)',
  translate_status tinyint not null default 2 comment '翻译状态:0待翻译 1机器初稿 2人工确认(默认2;仅2且text非空下发C端;0/1二期预留)',
  creator     bigint comment '创建人ID',
  create_time datetime comment '创建时间',
  updater     bigint comment '更新人ID',
  update_time datetime comment '更新时间',
  constraint pk_survey_text primary key (id)
) engine=innodb default charset=utf8mb4 comment='多语言翻译表(版本维度文案,随版本冻结;人工确认后生效;仅translate_status=2且text非空下发C端)';

create unique index uk_survey_text on survey_text (version_id, biz_type, biz_id, option_key, field, lang);
create index idx_survey_text_lang on survey_text (version_id, lang);
create index idx_survey_text_survey on survey_text (survey_id);

-- ------------------------------------------------------------
-- 系统级增量索引（《满意度问卷系统设计》§4.5）
-- ------------------------------------------------------------
create index idx_survey_ans_dlv   on survey_answer (delivery_id);
create index idx_survey_ans_pool  on survey_answer (survey_id, pool, valid_flag);
create index idx_survey_ans_valid on survey_answer (survey_id, version_id, valid_flag);
