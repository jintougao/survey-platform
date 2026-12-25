-- ============================================================
-- 满意度调查管理平台 —— 业务全量表（全量）：表 DDL（MySQL 8.x）
-- 规范：InnoDB / utf8mb4；标识符全小写 snake_case（表前缀 survey_）；雪花主键无自增；无数据库外键；全字段中文注释
-- 脚本分类（共 3 类）：
--   1. 系统表（建表 DDL / 初始化数据）：
--      script/sql/ry_vue_5.X.sql（仅系统表 DDL，不含初始化数据）
--      script/sql/ry_job.sql（SnailJob 调度表 DDL + SnailJob 初始化数据）
--      script/sql/survey_init_data.sql（框架与业务初始化数据的唯一来源）
--   2. 业务增量表（全量）：script/sql/survey_schema.sql（本脚本，50 张 survey_* 业务表）
--   3. 版本增量表：script/sql/update/（按版本号有序执行）
-- 执行顺序：ry_vue_5.X.sql（仅 DDL）→ ry_job.sql（启用调度时）→ survey_schema.sql（本脚本）→ survey_init_data.sql
-- ============================================================
set names utf8mb4;

create table question (
  id              bigint       not null comment '主键ID（题目库题目ID）',
  question_type   tinyint      not null comment '0单选 1多选 2评分 3长文本 4下拉 5短文本 6多空填空 7矩阵 8级联 9排序 10文件上传',
  rating_mode     tinyint      default 0 not null comment '评分题量表模式（仅question_type=2）：0数值量表（options_schema内min/max/step/labels） 1选项量表（options每项带score，不同选项不同分值）',
  lang            tinyint      default 0 not null comment '题目语言类型枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（本行基础字段为源语言文案；其他语言译文见question_text）',
  question_title  varchar(500) not null comment '题目标题（源语言）',
  question_text   longtext comment '题干（富文本）',
  fill_hint       varchar(500) comment '填写提示（作答页输入引导/占位文案）',
  options         longtext comment '选择题选项JSON：[{"key":"A","label":"满意","score":5}];排序题存候选项;评分题(rating_mode=1)每项score为分值（不同选项不同分值）;选项可带visibleRule做参数过滤',
  options_schema  longtext comment '复杂题型契约JSON(形状由各题型handler定义):评分(rating_mode=0){min,max,step,labels?};多空[{subKey,label,required,type,maxLength}];矩阵{rows,cols,mode};级联{levels,options,minDepth,requireFullPath};排序{allowPartial,minRanked};文件{minCount,maxCount,maxSizeMB,accept}',
  text_max_length int comment '文本/填空最大长度：长文本默认2000，短文本默认200',
  min_value       decimal(6,2) comment '评分题最小值（数值量表取options_schema.min；选项量表取选项score最小值；保存时同步，便于查询/统计归一）',
  max_value       decimal(6,2) comment '评分题最大值即该题满分（数值量表取options_schema.max；选项量表取选项score最大值；保存时同步，便于查询/统计归一）',
  belong_scope    tinyint      default 1 not null comment '可见范围：1全院通用 2本科室私有（按归属科室可见）',
  dept_id         bigint comment '归属科室ID（belong_scope=2 时生效；空=全院）',
  dept_name       varchar(200) comment '归属科室名称（冗余快照）',
  related_dept_id bigint comment '关联科室ID（可选，题目库级单值关联）',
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
  logic_flag     tinyint      default 0 not null comment '是否配置逻辑:1是 0否（模板逻辑规则：作为源题或目标题出现时置1）',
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

create table survey_template_logic_rule (
  id                 bigint   not null comment '主键ID',
  template_id        bigint   not null comment '模板ID',
  version_id         bigint   not null comment '模板版本ID（规则随版本冻结）',
  version_no         int      not null comment '版本号',
  rule_type          tinyint  not null comment '1跳题 2选项关联 3题目关联',
  rule_name          varchar(200) comment '规则名称/说明',
  src_question_id    bigint   not null comment '源题目ID（模板题目ID，survey_template_version_question.id；须为选择型0/1/4）',
  src_question_no    int      not null comment '源题目序号（冗余，便于排序与校验）',
  src_option_keys    longtext comment '触发选项JSON数组:["A","B"]；跳题/题目关联必填；选项关联为空=源题全部已选项',
  target_question_id bigint comment '目标题目ID（模板题目ID，survey_template_version_question.id）；跳题直接结束时为空',
  target_question_no int comment '目标题目序号；跳题直接结束时为空',
  jump_end_flag      tinyint  default 0 not null comment '仅rule_type=1:1直接结束问卷 0否',
  creator            bigint comment '创建人ID',
  create_time        datetime comment '创建时间',
  updater            bigint comment '更新人ID',
  update_time        datetime comment '更新时间',
  constraint pk_survey_template_logic_rule primary key (id)
) engine=innodb default charset=utf8mb4 comment='模板逻辑规则表(模板版本维度):跳题/选项关联/题目关联';

create index idx_survey_tpl_lr_ver on survey_template_logic_rule (version_id, rule_type);
create index idx_survey_tpl_lr_src on survey_template_logic_rule (version_id, src_question_id);
create index idx_survey_tpl_lr_tgt on survey_template_logic_rule (version_id, target_question_id);

create table survey_answer (
  id               bigint    not null comment '主键ID',
  survey_id        bigint    not null comment '问卷ID',
  version_id       bigint    not null comment '版本ID',
  version_no       int     not null comment '版本号冗余',
  user_id          bigint comment '作答人用户ID（匿名模式为空）',
  user_name        varchar(100) comment '作答人姓名（匿名模式为空）',
  dept_id          bigint comment '作答人部门ID（匿名模式强制为空）',
  dept_name        varchar(200) comment '作答人部门名称（匿名模式强制为空）',
  visit_dept_id    bigint comment '就诊科室ID（患者答卷的就诊科室；非作答人所属部门dept_id）',
  visit_dept_name  varchar(200) comment '就诊科室名称（冗余快照）',
  visit_type       tinyint comment '就诊类型：1门诊 2急诊 3住院 4体检 5其他（字典survey_visit_type）',
  anon_key         varchar(64) comment '匿名键：GLOBAL=HMAC(salt,userId)；PER_SURVEY=HMAC(salt,surveyId:userId)',
  unique_key       varchar(200) comment '唯一键：NULL不限；见 §5.5 格式；软删/作废不释放',
  biz_key          varchar(100) comment '业务标识值(就诊号/工号等)，展示与导出脱敏、不入日志；类型取所属版本survey_version.biz_key_type',
  biz_serial       varchar(64) comment '流水号，同一业务标识下区分多次就诊/多份',
  batch_no         varchar(64) comment '调查批次号，limit_scope=4 唯一维度',
  revision         int    default 1 not null comment '提交修订号：默认1；可覆盖提交原地修订+1，以最后一次为准',
  status           tinyint     default 1 not null comment '答卷状态：1有效 2作废（软删用enable=9）',
  submit_time      datetime     not null comment '提交时间',
  duration_seconds int comment '作答耗时（秒，参考）',
  rating_count     int       default 0 not null comment '评分题数量（本答卷作答的评分题数，提交时快照）',
  user_score       decimal(10,2) comment '用户得分（各评分题得分合计，提交时快照；无评分题为空）',
  full_score       decimal(10,2) comment '评分题总分（各评分题满分合计，提交时快照；无评分题为空）',
  score_rate       decimal(6,2) comment '得分率（0-100：user_score/full_score*100，保留2位；无评分题或满分为0为空）',
  satisfaction_score decimal(6,2) comment '作答人满意度（0-100，提交时快照：默认取评分题得分率score_rate，配置满意度指标口径时按口径计算；无评分题/无口径为空）',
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
create index idx_survey_ans_visit  on survey_answer (survey_id, visit_dept_id, visit_type);
create index idx_survey_ans_biz    on survey_answer (survey_id, biz_key);
create index idx_survey_ans_batch  on survey_answer (survey_id, batch_no);

create table survey_answer_detail (
  id             bigint    not null comment '主键ID',
  answer_id      bigint    not null comment '答卷头ID',
  question_id    bigint    not null comment '版本题目ID（survey_version_question.id；问卷/版本/题目序号/题型由question_id关联取得，不冗余存储）',
  answer_options varchar(1000) comment '选项键升序逗号串（题型0/1/4；题型2选项量表存所选选项key）',
  answer_text    longtext comment '文本/填空答案',
  rating_value   decimal(6,2) comment '评分值（题型2：数值量表=作答数值；选项量表=所选选项score，服务端按题目定义计算）',
  score_flag     tinyint    default 0 not null comment '是否评分题：1是 0否（题型2；提交时按题目定义快照）',
  user_score     decimal(8,2) comment '用户得分（评分题：数值量表=rating_value；选项量表=所选选项score；非评分题为空）',
  full_score     decimal(8,2) comment '该题满分（评分题：数值量表=max_value；选项量表=选项最大score；非评分题为空）',
  answer_json    longtext comment '结构化答案:多空[{subKey,value}];矩阵[{rowKey,values}];级联{path:[...]};排序{order:[...]};文件[{fileId,fileName,size,sha256}];不建索引、不支持结构化检索',
  constraint pk_survey_answer_detail primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷答卷逐题明细';

create unique index uk_survey_ans_d  on survey_answer_detail (answer_id, question_id);
create index idx_survey_ans_d_q on survey_answer_detail (question_id);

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
-- 版本级文案多语言翻译表（v1.6 / v2.4；随版本冻结；人工确认后生效，仅translate_status=2且text非空下发C端）
-- 定位:只承载问卷版本自身文案的译文(问卷标题/说明/按钮界面文案/结束页文案/版本题目reminder_text)，非题目译文
-- 与题目库级 question_text 分工:题目题干/标题/填写提示/选项/题型契约文案的译文跟题目走，存question_text，被所有引用该题的问卷与模板共享
-- 本表仅 biz_type=6(版本题目reminder_text) 关联 survey_version_question.id；1/2/7/8 为问卷/版本级文案，与题目无直接关联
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
) engine=innodb default charset=utf8mb4 comment='版本级文案多语言翻译表(问卷版本自身文案译文,非题目译文,随版本冻结;人工确认后生效;仅translate_status=2且text非空下发C端)';

create unique index uk_survey_text on survey_text (version_id, biz_type, biz_id, option_key, field, lang);
create index idx_survey_text_lang on survey_text (version_id, lang);
create index idx_survey_text_survey on survey_text (survey_id);

-- ------------------------------------------------------------
-- 系统级增量索引（《满意度问卷系统设计》§4.5）
-- ------------------------------------------------------------
create index idx_survey_ans_dlv   on survey_answer (delivery_id);
create index idx_survey_ans_pool  on survey_answer (survey_id, pool, valid_flag);
create index idx_survey_ans_valid on survey_answer (survey_id, version_id, valid_flag);


-- ------------------------------------------------------------
-- 4.4.1 审批流程配置
-- ------------------------------------------------------------
create table survey_approval_flow (
  id                    bigint       not null comment '主键ID',
  dept_id               bigint       comment '适用科室id（为空=全院默认）',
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
  task_mode        tinyint     default 1 not null comment '任务模式：1或签(任一通过，默认) 2会签(全部通过)',
  required_role_key varchar(100) comment '要求角色标识（指定用户节点为空）',
  org_scope        varchar(10)  default 'GLOBAL' not null comment '机构范围：DEPT 科室 / GLOBAL 全局',
  org_id           bigint comment '机构ID（快照）',
  org_name         varchar(200) comment '机构名称（快照）',
  assignee_id      bigint comment '处理人ID（会签为指定人；或签为空、首个通过者填入；提交人与审批人同一人自动通过时填提交人）',
  assignee_name    varchar(100) comment '处理人姓名（会签为指定人；或签为空、首个通过者填入；提交人与审批人同一人自动通过时填提交人）',
  status           tinyint     default 0 not null comment '0待处理 1已通过 2已驳回 3已失效',
  act_time         datetime comment '处理时间',
  comment_         varchar(2000) comment '审批意见/自动通过提示语（保留字列，实体需@TableField("comment_")）',
  create_time      datetime comment '创建时间',
  constraint pk_survey_approval_task primary key (id)
) engine=innodb default charset=utf8mb4 comment='问卷审批任务记录表（层级内的或签/会签任务）';

create index idx_survey_task_appr on survey_approval_task (approval_id, level_no, status);
create index idx_survey_task_user on survey_approval_task (assignee_id, status);
create index idx_survey_task_role on survey_approval_task (org_id, required_role_key, status);

create table survey_notification (
  id          bigint        not null comment '主键ID',
  user_id     bigint        not null comment '接收人用户ID',
  user_name   varchar(100)  comment '接收人姓名（快照）',
  module      tinyint       not null comment '通知模块：1问卷审批 2工单审批',
  event_type  varchar(64)   not null comment '触发动作编码：SUBMIT_APPROVER/L1_PASS_SUBMITTER/L1_PASS_OTHER/L1_PASS_NEXT/L1_REJECT_SUBMITTER/L1_REJECT_OTHER/L2_PASS_SUBMITTER/L2_PASS_OTHER/L2_REJECT_SUBMITTER/L2_REJECT_OTHER',
  biz_id      bigint        not null comment '业务对象ID（问卷ID/工单ID）',
  ref_id      bigint        comment '关联次级ID（版本ID/审批实例ID，可空）',
  title       varchar(200)  not null comment '通知标题',
  content     varchar(1000) not null comment '通知内容',
  read_flag   tinyint       default 0 not null comment '阅读状态：0未读 1已读',
  read_time   datetime      comment '阅读时间',
  create_time datetime      comment '创建时间',
  constraint pk_survey_notification primary key (id)
) engine=innodb default charset=utf8mb4 comment='站内通知消息表';

create index idx_survey_notif_user on survey_notification (user_id, read_flag, create_time);
create index idx_survey_notif_biz on survey_notification (module, biz_id);

create table survey_todo (
  id          bigint        not null comment '主键ID',
  user_id     bigint        not null comment '待办处理人用户ID',
  user_name   varchar(100)  comment '待办处理人姓名（快照）',
  module      tinyint       not null comment '待办模块：1问卷审批 2工单审批',
  biz_id      bigint        not null comment '业务对象ID（问卷ID/工单ID）',
  ref_id      bigint        comment '关联次级ID（版本ID/工单ID，可空）',
  approval_id bigint        comment '审批实例ID（survey_approval.id，可空）',
  task_id     bigint        comment '审批任务ID（survey_approval_task.id，可空）',
  level_no    int           comment '审批层级：1科室领导 2院级管理员',
  title       varchar(200)  not null comment '待办标题',
  content     varchar(1000) comment '待办内容',
  status      tinyint       default 0 not null comment '状态：0待处理 1已处理 2已失效',
  handle_time datetime      comment '处理/失效时间',
  create_time datetime      comment '创建时间',
  constraint pk_survey_todo primary key (id)
) engine=innodb default charset=utf8mb4 comment='用户待办表';

create index idx_survey_todo_user on survey_todo (user_id, status, create_time);
create index idx_survey_todo_approval on survey_todo (approval_id, status);
create index idx_survey_todo_task on survey_todo (task_id);

-- ------------------------------------------------------------
-- 投放域
-- ------------------------------------------------------------
create table survey_delivery (
  id                  bigint       not null comment '主键ID',
  survey_id           bigint       not null comment '问卷 id',
  version_id          bigint       not null comment '锁定版本 id（须为生效版本）',
  task_name           varchar(200) comment '任务名称',
  target_type         tinyint      comment '投放对象 1 患者（对外） 2 员工（对内）',
  target_scope        longtext     comment '定性范围：JSON：{deptIds:[], tags:[], filters:[...], userIds?:[],  customFields:{}}',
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
  survey_id       bigint       comment '问卷 id',
  version_id      bigint       comment '版本 id（可空）',
  link_no         varchar(64)  comment '入口码（可空）',
  source_ip_hash  varchar(64)  comment '来源 IP 哈希（HMAC-SHA256 加盐，不存明文；仅用于频控计数与日志关联）',
  device_hash     varchar(64)  comment '设备种子哈希（可空）',
  hit_policy      varchar(64)  comment '命中策略：IP_RATE / SUBJECT_RATE / daily_limit / total_limit / UNIQUE_REJECT / TOO_FAST / ACCESS_DENIED',
  action          varchar(16)  comment 'BLOCK 拦截 / PASS 放行',
  request_summary varchar(500) comment '请求摘要（不落答案内容/业务 id 明文）',
  duration_seconds int         comment '作答耗时（秒，参考；提交类请求命中时记录，可空）',
  create_time     datetime     comment '命中时间（请求发生时间）',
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
