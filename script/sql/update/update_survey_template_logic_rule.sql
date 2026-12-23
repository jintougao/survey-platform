-- 存量环境升级：新增模板逻辑规则表（模板版本维度：跳题 / 选项关联 / 题目关联）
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
