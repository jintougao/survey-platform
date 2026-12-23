-- 存量环境升级：新增站内通知消息表与用户待办表（审批通知 + 实际审批人待办）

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
