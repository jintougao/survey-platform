-- 存量环境升级：审批任务机构范围列改为字符串（DEPT/GLOBAL，与实体/快照/接口字段一致），指定用户节点 required_role_key 允许为空
alter table survey_approval_task modify column required_role_key varchar(100) comment '要求角色标识（指定用户节点为空）';
alter table survey_approval_task modify column org_scope varchar(10) not null default 'GLOBAL' comment '机构范围：DEPT 科室 / GLOBAL 全局';

-- 存量 int 值换算：1 机构 -> DEPT；2 全局 -> GLOBAL
update survey_approval_task set org_scope = 'DEPT' where org_scope = '1';
update survey_approval_task set org_scope = 'GLOBAL' where org_scope = '2';
