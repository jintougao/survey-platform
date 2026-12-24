-- ============================================================
-- 满意度调查管理平台 —— 初始化数据（MySQL 8.x，唯一初始化数据脚本）
-- 依据：《满意度问卷系统设计》v1.8 §4.9 / §5.2 / §6.2.1 / §3.0.4；组织架构以原型 system-org.html 为准
-- 内容：1) 框架基础数据：租户/部门/用户/岗位/角色/菜单/
--          用户角色/角色菜单/用户岗位/字典类型与数据/系统参数/OSS 配置/客户端
--       2) 问卷业务数据：业务字典、三档业务角色、业务菜单与权限码、角色菜单授权、
--          survey.* 系统参数、默认审批流程、默认按需建单触发规则
-- 脚本分类（共 3 类）：
--   1. 系统表（建表 DDL / 初始化数据）：
--      script/sql/ry_vue_5.X.sql（仅系统表 DDL，不含初始化数据）
--      script/sql/ry_job.sql（SnailJob 调度表 DDL + SnailJob 初始化数据）
--      script/sql/survey_init_data.sql（本脚本，框架与业务初始化数据的唯一来源）
--   2. 业务增量表（全量）：script/sql/survey_schema.sql（50 张 survey_* 业务表）
--   3. 版本增量表：script/sql/update/（按版本号有序执行）
-- 说明：
--   1. 仅用于全新环境一次性初始化（不含幂等去重）；重复执行前请清理对应主键行
--   2. 执行顺序：ry_vue_5.X.sql（仅 DDL）→ ry_job.sql（启用调度时）→ survey_schema.sql
--      → 本脚本；本脚本在全部 sys_* 与 survey_* 表建表后执行
--   3. ID 段规划（框架段与问卷段无主键/编码交集）：
--      框架：sys_tenant 1 / sys_dept 100-260（59 个节点）/ sys_user 1 / sys_post 1-4 /
--            sys_role 1 / sys_menu 1-1623（107 条）/ sys_dict_type 1-12 / sys_dict_data 1-38 /
--            sys_config 1-11 / sys_oss_config 1-5 / sys_client 1-2
--      问卷：sys_role 101-103 / sys_menu 2000-2168（目录 2000、菜单 2001-2022、按钮 2101-2168）
--            / sys_dict_type 1001-1032 / sys_dict_data 1001-1140 / sys_config 101-135
--            / survey_approval_flow 1-60 / survey_ticket_trigger_rule 1-4,6
--   4. 组织架构（sys_dept，依据原型 system-org.html）：
--      一级 100 北大医院 → 二级 101 职能科室 / 102 临床科室 / 103 医技科室
--      → 三级科室 201-205（职能 5 家）、211-250（临床 40 家）、251-260（医技 10 家），共 59 个部门节点；
--      leader 为负责人 user_id（初始为空，可在[系统管理-部门管理]维护）
--   5. 审批流程（survey_approval_flow）按组织架构初始化：
--      1 行全局默认（dept_id 为空，科室无单独配置时回退）+ 59 个部门节点各 1 行
--      （dept_id/dept_name 与 sys_dept 一一对应）；每行一级=dept_leader、二级=hospital_admin、时限 24h
--   6. 用户初始归属：仅 admin→201 医院办公室（框架演示用户 test/test1 已清理）
--   7. 框架初始化数据的 create_dept 统一指向 201（医院办公室，admin 所属部门）
--   8. 字典数据中标记"示例"的条目（模板分类/人群/痛点/满意度等级）可按院方口径调整
--   9. 角色菜单预置：院级管理员 101 = 系统管理框架菜单（原上游角色 3 非演示菜单迁移）+ 全部业务菜单与按钮；
--      科室领导 102 / 科室接口人 103 = 按《满意度问卷系统设计》§6.2.1 权限矩阵预置菜单与按钮，
--      矩阵中"需授权"项默认不预置，可在 [系统管理-角色管理] 按需勾选
--  10. 密钥类配置（salt / sign-secret / api-key 等）不入库明文，请在部署配置中心设置
-- ============================================================
set names utf8mb4;

-- ------------------------------------------------------------
-- 1. 框架基础数据（由原 ry_vue_5.X.sql 迁移）
-- ------------------------------------------------------------

-- 1.1 租户（sys_tenant）
insert into sys_tenant values(1, '000000', '管理组', '15888888888', 'XXX有限公司', null, null, '多租户通用后台管理管理系统', null, null, null, null, -1, '0', '0', 201, 1, sysdate(), null, null);

-- 1.2 部门（sys_dept；组织架构依据原型 system-org.html）
--     一级 100 北大医院 → 二级 101 职能科室 / 102 临床科室 / 103 医技科室 → 三级科室 201-260
insert into sys_dept values(100, '000000', 0, '0', '北大医院', null, 0, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(101, '000000', 100, '0,100', '职能科室', null, 1, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(201, '000000', 101, '0,100,101', '医院办公室', null, 1, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(202, '000000', 101, '0,100,101', '党办', null, 2, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(203, '000000', 101, '0,100,101', '工会', null, 3, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(204, '000000', 101, '0,100,101', '团委', null, 4, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(205, '000000', 101, '0,100,101', '医务部', null, 5, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(102, '000000', 100, '0,100', '临床科室', null, 2, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(211, '000000', 102, '0,100,102', '消化内科（含内镜室）', null, 1, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(212, '000000', 102, '0,100,102', '儿科（含新生儿科）', null, 2, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(213, '000000', 102, '0,100,102', '耳鼻咽喉科', null, 3, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(214, '000000', 102, '0,100,102', '放射治疗科', null, 4, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(215, '000000', 102, '0,100,102', '风湿免疫科', null, 5, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(216, '000000', 102, '0,100,102', '妇产中心', null, 6, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(217, '000000', 102, '0,100,102', '肝胆胰外科', null, 7, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(218, '000000', 102, '0,100,102', '感染性疾病科', null, 8, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(219, '000000', 102, '0,100,102', '骨关节科', null, 9, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(220, '000000', 102, '0,100,102', '呼吸与危重症医学科', null, 10, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(221, '000000', 102, '0,100,102', '急诊科', null, 11, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(222, '000000', 102, '0,100,102', '脊柱外科', null, 12, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(223, '000000', 102, '0,100,102', '康复医学科', null, 13, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(224, '000000', 102, '0,100,102', '口腔医学中心', null, 14, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(225, '000000', 102, '0,100,102', '泌尿外科', null, 15, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(226, '000000', 102, '0,100,102', '内分泌科', null, 16, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(227, '000000', 102, '0,100,102', '皮肤性病科', null, 17, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(228, '000000', 102, '0,100,102', '全科医学科', null, 18, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(229, '000000', 102, '0,100,102', '乳腺甲状腺外科', null, 19, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(230, '000000', 102, '0,100,102', '神经内科', null, 20, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(231, '000000', 102, '0,100,102', '神经外科', null, 21, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(232, '000000', 102, '0,100,102', '肾内科（含血液透析室）', null, 22, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(233, '000000', 102, '0,100,102', '生殖医学科', null, 23, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(234, '000000', 102, '0,100,102', '手足与血管外科', null, 24, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(235, '000000', 102, '0,100,102', '特诊老年科', null, 25, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(236, '000000', 102, '0,100,102', '疼痛科', null, 26, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(237, '000000', 102, '0,100,102', '微创介入科', null, 27, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(238, '000000', 102, '0,100,102', '胃肠外科', null, 28, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(239, '000000', 102, '0,100,102', '显微淋巴外科', null, 29, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(240, '000000', 102, '0,100,102', '心血管内科二病区', null, 30, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(241, '000000', 102, '0,100,102', '心血管内科一病区', null, 31, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(242, '000000', 102, '0,100,102', '心血管外科', null, 32, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(243, '000000', 102, '0,100,102', '胸外科', null, 33, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(244, '000000', 102, '0,100,102', '血液内科（含血液日间与移植病房）', null, 34, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(245, '000000', 102, '0,100,102', '眼科', null, 35, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(246, '000000', 102, '0,100,102', '运动医学科', null, 36, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(247, '000000', 102, '0,100,102', '整形外科', null, 37, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(248, '000000', 102, '0,100,102', '中医科', null, 38, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(249, '000000', 102, '0,100,102', '肿瘤内科', null, 39, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(250, '000000', 102, '0,100,102', '重症医学科', null, 40, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(103, '000000', 100, '0,100', '医技科室', null, 3, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(251, '000000', 103, '0,100,103', '超声介入病房', null, 1, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(252, '000000', 103, '0,100,103', '核医学科', null, 2, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(253, '000000', 103, '0,100,103', '药学部', null, 3, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(254, '000000', 103, '0,100,103', '超声医学科', null, 4, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(255, '000000', 103, '0,100,103', '医学检验科', null, 5, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(256, '000000', 103, '0,100,103', '病理科', null, 6, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(257, '000000', 103, '0,100,103', '输血科', null, 7, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(258, '000000', 103, '0,100,103', '手术室', null, 8, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(259, '000000', 103, '0,100,103', '医学影像科', null, 9, null, null, null, '0', '0', 201, 1, sysdate(), null, null);
insert into sys_dept values(260, '000000', 103, '0,100,103', '消毒供应室', null, 10, null, null, null, '0', '0', 201, 1, sysdate(), null, null);

-- 1.3 用户（sys_user；仅保留 admin→201 医院办公室）
insert into sys_user values(1, '000000', 201, 'admin', '研发管理员', 'sys_user', 'crazyLionLi@163.com', '15888888888', '1', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 201, 1, sysdate(), null, null, '管理员');

-- 1.4 岗位（sys_post）
insert into sys_post values(1, '000000', 201, 'ceo',  null, '院长',    1, '0', 201, 1, sysdate(), null, null, '');
insert into sys_post values(2, '000000', 100, 'se',   null, '科室领导',  2, '0', 201, 1, sysdate(), null, null, '');
insert into sys_post values(3, '000000', 100, 'hr',   null, '科室接口人',  3, '0', 201, 1, sysdate(), null, null, '');
insert into sys_post values(4, '000000', 100, 'user', null, '普通用户',  4, '0', 201, 1, sysdate(), null, null, '');

-- 1.5 角色（sys_role；仅保留超级管理员 1，上游演示角色 3/4 已清理；业务角色见第 3 节 101-103）
insert into sys_role values(1, '000000', '超级管理员',  'superadmin',  1, 1, 1, 1, '0', '0', 201, 1, sysdate(), null, null, '超级管理员');

-- 1.6 用户-角色（sys_user_role）
insert into sys_user_role values ('1', '1');

-- 1.7 用户-岗位（sys_user_post）
insert into sys_user_post values ('1', '1');

-- 1.8 菜单与权限码（sys_menu；框架菜单 1-1623）
-- 一级菜单
insert into sys_menu values('1', '系统管理', '0', '1', 'system',           null, '', 1, 0, 'M', '0', '0', '', 'system',   201, 1, sysdate(), null, null, '系统管理目录');
insert into sys_menu values('6', '租户管理', '0', '2', 'tenant',           null, '', 1, 0, 'M', '0', '0', '', 'chart',    201, 1, sysdate(), null, null, '租户管理目录');
insert into sys_menu values('2', '系统监控', '0', '3', 'monitor',          null, '', 1, 0, 'M', '0', '0', '', 'monitor',  201, 1, sysdate(), null, null, '系统监控目录');
insert into sys_menu values('3', '系统工具', '0', '4', 'tool',             null, '', 1, 0, 'M', '0', '0', '', 'tool',     201, 1, sysdate(), null, null, '系统工具目录');
-- 二级菜单
insert into sys_menu values('100',  '用户管理',     '1',   '1', 'user',             'system/user/index',            '', 1, 0, 'C', '0', '0', 'system:user:list',            'user',          201, 1, sysdate(), null, null, '用户管理菜单');
insert into sys_menu values('101',  '角色管理',     '1',   '2', 'role',             'system/role/index',            '', 1, 0, 'C', '0', '0', 'system:role:list',            'peoples',       201, 1, sysdate(), null, null, '角色管理菜单');
insert into sys_menu values('102',  '菜单管理',     '1',   '3', 'menu',             'system/menu/index',            '', 1, 0, 'C', '0', '0', 'system:menu:list',            'tree-table',    201, 1, sysdate(), null, null, '菜单管理菜单');
insert into sys_menu values('103',  '部门管理',     '1',   '4', 'dept',             'system/dept/index',            '', 1, 0, 'C', '0', '0', 'system:dept:list',            'tree',          201, 1, sysdate(), null, null, '部门管理菜单');
insert into sys_menu values('104',  '岗位管理',     '1',   '5', 'post',             'system/post/index',            '', 1, 0, 'C', '0', '0', 'system:post:list',            'post',          201, 1, sysdate(), null, null, '岗位管理菜单');
insert into sys_menu values('105',  '字典管理',     '1',   '6', 'dict',             'system/dict/index',            '', 1, 0, 'C', '0', '0', 'system:dict:list',            'dict',          201, 1, sysdate(), null, null, '字典管理菜单');
insert into sys_menu values('106',  '参数设置',     '1',   '7', 'config',           'system/config/index',          '', 1, 0, 'C', '0', '0', 'system:config:list',          'edit',          201, 1, sysdate(), null, null, '参数设置菜单');
insert into sys_menu values('107',  '通知公告',     '1',   '8', 'notice',           'system/notice/index',          '', 1, 0, 'C', '0', '0', 'system:notice:list',          'message',       201, 1, sysdate(), null, null, '通知公告菜单');
insert into sys_menu values('108',  '日志管理',     '1',   '9', 'log',              '',                             '', 1, 0, 'M', '0', '0', '',                            'log',           201, 1, sysdate(), null, null, '日志管理菜单');
insert into sys_menu values('109',  '在线用户',     '2',   '1', 'online',           'monitor/online/index',         '', 1, 0, 'C', '0', '0', 'monitor:online:list',         'online',        201, 1, sysdate(), null, null, '在线用户菜单');
insert into sys_menu values('113',  '缓存监控',     '2',   '5', 'cache',            'monitor/cache/index',          '', 1, 0, 'C', '0', '0', 'monitor:cache:list',          'redis',         201, 1, sysdate(), null, null, '缓存监控菜单');
insert into sys_menu values('115',  '代码生成',     '3',   '2', 'gen',              'tool/gen/index',               '', 1, 0, 'C', '0', '0', 'tool:gen:list',               'code',          201, 1, sysdate(), null, null, '代码生成菜单');
insert into sys_menu values('121',  '租户管理',     '6',   '1', 'tenant',           'system/tenant/index',          '', 1, 0, 'C', '0', '0', 'system:tenant:list',          'list',          201, 1, sysdate(), null, null, '租户管理菜单');
insert into sys_menu values('122',  '租户套餐管理',  '6',   '2', 'tenantPackage',    'system/tenantPackage/index',   '', 1, 0, 'C', '0', '0', 'system:tenantPackage:list',   'form',          201, 1, sysdate(), null, null, '租户套餐管理菜单');
insert into sys_menu values('123',  '客户端管理',   '1',   '11', 'client',           'system/client/index',          '', 1, 0, 'C', '0', '0', 'system:client:list',          'international', 201, 1, sysdate(), null, null, '客户端管理菜单');
insert into sys_menu values('116', '修改生成配置',  '3',   '2', 'gen-edit/index/:tableId', 'tool/gen/editTable', '', 1, 1, 'C', '1', '0', 'tool:gen:edit',           '#',               201, 1, sysdate(), null, null, '/tool/gen');
insert into sys_menu values('130', '分配用户',     '1',   '2', 'role-auth/user/:roleId', 'system/role/authUser', '', 1, 1, 'C', '1', '0', 'system:role:edit',      '#',               201, 1, sysdate(), null, null, '/system/role');
insert into sys_menu values('131', '分配角色',     '1',   '1', 'user-auth/role/:userId', 'system/user/authRole', '', 1, 1, 'C', '1', '0', 'system:user:edit',      '#',               201, 1, sysdate(), null, null, '/system/user');
insert into sys_menu values('132', '字典数据',     '1',   '6', 'dict-data/index/:dictId', 'system/dict/data', '', 1, 1, 'C', '1', '0', 'system:dict:list',         '#',               201, 1, sysdate(), null, null, '/system/dict');
insert into sys_menu values('133', '文件配置管理',  '1',   '10', 'oss-config/index',              'system/oss/config', '', 1, 1, 'C', '1', '0', 'system:ossConfig:list',  '#',                201, 1, sysdate(), null, null, '/system/oss');

-- oss菜单
insert into sys_menu values('118',  '文件管理',     '1',   '10', 'oss',              'system/oss/index',            '', 1, 0, 'C', '0', '0', 'system:oss:list',              'upload',        201, 1, sysdate(), null, null, '文件管理菜单');
-- snail-job server控制台
insert into sys_menu values('120',  '任务调度中心',  '2',   '6',  'snailjob',     'monitor/snailjob/index',    '', 1, 0, 'C', '0', '0', 'monitor:snailjob:list',          'job',           201, 1, sysdate(), null, null, 'SnailJob控制台菜单');

-- 三级菜单
insert into sys_menu values('500',  '操作日志', '108', '1', 'operlog',    'monitor/operlog/index',    '', 1, 0, 'C', '0', '0', 'monitor:operlog:list',    'form',          201, 1, sysdate(), null, null, '操作日志菜单');
insert into sys_menu values('501',  '登录日志', '108', '2', 'logininfor', 'monitor/logininfor/index', '', 1, 0, 'C', '0', '0', 'monitor:logininfor:list', 'logininfor',    201, 1, sysdate(), null, null, '登录日志菜单');
-- 用户管理按钮
insert into sys_menu values('1001', '用户查询', '100', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:query',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1002', '用户新增', '100', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:add',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1003', '用户修改', '100', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:edit',           '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1004', '用户删除', '100', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:remove',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1005', '用户导出', '100', '5',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:export',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1006', '用户导入', '100', '6',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:import',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1007', '重置密码', '100', '7',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:resetPwd',       '#', 201, 1, sysdate(), null, null, '');
-- 角色管理按钮
insert into sys_menu values('1008', '角色查询', '101', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:query',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1009', '角色新增', '101', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:add',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1010', '角色修改', '101', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:edit',           '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1011', '角色删除', '101', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:remove',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1012', '角色导出', '101', '5',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:export',         '#', 201, 1, sysdate(), null, null, '');
-- 菜单管理按钮
insert into sys_menu values('1013', '菜单查询', '102', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:query',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1014', '菜单新增', '102', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:add',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1015', '菜单修改', '102', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:edit',           '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1016', '菜单删除', '102', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:remove',         '#', 201, 1, sysdate(), null, null, '');
-- 部门管理按钮
insert into sys_menu values('1017', '部门查询', '103', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:query',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1018', '部门新增', '103', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:add',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1019', '部门修改', '103', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:edit',           '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1020', '部门删除', '103', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:remove',         '#', 201, 1, sysdate(), null, null, '');
-- 岗位管理按钮
insert into sys_menu values('1021', '岗位查询', '104', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:query',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1022', '岗位新增', '104', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:add',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1023', '岗位修改', '104', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:edit',           '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1024', '岗位删除', '104', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:remove',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1025', '岗位导出', '104', '5',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:export',         '#', 201, 1, sysdate(), null, null, '');
-- 字典管理按钮
insert into sys_menu values('1026', '字典查询', '105', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:query',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1027', '字典新增', '105', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:add',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1028', '字典修改', '105', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:edit',           '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1029', '字典删除', '105', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:remove',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1030', '字典导出', '105', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:export',         '#', 201, 1, sysdate(), null, null, '');
-- 参数设置按钮
insert into sys_menu values('1031', '参数查询', '106', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:query',        '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1032', '参数新增', '106', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:add',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1033', '参数修改', '106', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:edit',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1034', '参数删除', '106', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:remove',       '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1035', '参数导出', '106', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:export',       '#', 201, 1, sysdate(), null, null, '');
-- 通知公告按钮
insert into sys_menu values('1036', '公告查询', '107', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:query',        '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1037', '公告新增', '107', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:add',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1038', '公告修改', '107', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:edit',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1039', '公告删除', '107', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:remove',       '#', 201, 1, sysdate(), null, null, '');
-- 操作日志按钮
insert into sys_menu values('1040', '操作查询', '500', '1', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:query',      '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1041', '操作删除', '500', '2', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:remove',     '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1042', '日志导出', '500', '4', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:export',     '#', 201, 1, sysdate(), null, null, '');
-- 登录日志按钮
insert into sys_menu values('1043', '登录查询', '501', '1', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:query',   '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1044', '登录删除', '501', '2', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:remove',  '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1045', '日志导出', '501', '3', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:export',  '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1050', '账户解锁', '501', '4', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:unlock',  '#', 201, 1, sysdate(), null, null, '');
-- 在线用户按钮
insert into sys_menu values('1046', '在线查询', '109', '1', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:online:query',       '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1047', '批量强退', '109', '2', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:online:batchLogout', '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1048', '单条强退', '109', '3', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:online:forceLogout', '#', 201, 1, sysdate(), null, null, '');
-- 代码生成按钮
insert into sys_menu values('1055', '生成查询', '115', '1', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:query',             '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1056', '生成修改', '115', '2', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:edit',              '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1057', '生成删除', '115', '3', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:remove',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1058', '导入代码', '115', '2', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:import',            '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1059', '预览代码', '115', '4', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:preview',           '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1060', '生成代码', '115', '5', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:code',              '#', 201, 1, sysdate(), null, null, '');
-- oss相关按钮
insert into sys_menu values('1600', '文件查询', '118', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:query',        '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1601', '文件上传', '118', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:upload',       '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1602', '文件下载', '118', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:download',     '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1603', '文件删除', '118', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:remove',       '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1620', '配置列表', '118', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:list',        '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1621', '配置添加', '118', '6', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:add',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1622', '配置编辑', '118', '6', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:edit',        '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1623', '配置删除', '118', '6', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:remove',      '#', 201, 1, sysdate(), null, null, '');

-- 租户管理相关按钮
insert into sys_menu values ('1606', '租户查询', '121', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:query',   '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1607', '租户新增', '121', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:add',     '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1608', '租户修改', '121', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:edit',    '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1609', '租户删除', '121', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:remove',  '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1610', '租户导出', '121', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:export',  '#', 201, 1, sysdate(), null, null, '');
-- 租户套餐管理相关按钮
insert into sys_menu values ('1611', '租户套餐查询', '122', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:query',   '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1612', '租户套餐新增', '122', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:add',     '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1613', '租户套餐修改', '122', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:edit',    '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1614', '租户套餐删除', '122', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:remove',  '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values ('1615', '租户套餐导出', '122', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:export',  '#', 201, 1, sysdate(), null, null, '');
-- 客户端管理按钮
insert into sys_menu values('1061', '客户端管理查询', '123', '1',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:query',        '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1062', '客户端管理新增', '123', '2',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:add',          '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1063', '客户端管理修改', '123', '3',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:edit',         '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1064', '客户端管理删除', '123', '4',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:remove',       '#', 201, 1, sysdate(), null, null, '');
insert into sys_menu values('1065', '客户端管理导出', '123', '5',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:export',       '#', 201, 1, sysdate(), null, null, '');

-- 1.9 角色-菜单授权（sys_role_menu；院级管理员 101 的系统管理框架菜单）
--     上游演示角色 3/4（test1/test2）已清理；原框架角色 3 的非演示系统管理菜单授权迁移给院级管理员 101
--     （§6.2.1：组织/用户/角色/菜单/参数/字典/日志等系统管理仅院级管理员）；业务菜单授权见第 5 节
insert into sys_role_menu values (101, 1);
insert into sys_role_menu values (101, 100);
insert into sys_role_menu values (101, 101);
insert into sys_role_menu values (101, 102);
insert into sys_role_menu values (101, 103);
insert into sys_role_menu values (101, 104);
insert into sys_role_menu values (101, 105);
insert into sys_role_menu values (101, 106);
insert into sys_role_menu values (101, 107);
insert into sys_role_menu values (101, 108);
insert into sys_role_menu values (101, 118);
insert into sys_role_menu values (101, 123);
insert into sys_role_menu values (101, 130);
insert into sys_role_menu values (101, 131);
insert into sys_role_menu values (101, 132);
insert into sys_role_menu values (101, 133);
insert into sys_role_menu values (101, 500);
insert into sys_role_menu values (101, 501);
insert into sys_role_menu values (101, 1001);
insert into sys_role_menu values (101, 1002);
insert into sys_role_menu values (101, 1003);
insert into sys_role_menu values (101, 1004);
insert into sys_role_menu values (101, 1005);
insert into sys_role_menu values (101, 1006);
insert into sys_role_menu values (101, 1007);
insert into sys_role_menu values (101, 1008);
insert into sys_role_menu values (101, 1009);
insert into sys_role_menu values (101, 1010);
insert into sys_role_menu values (101, 1011);
insert into sys_role_menu values (101, 1012);
insert into sys_role_menu values (101, 1013);
insert into sys_role_menu values (101, 1014);
insert into sys_role_menu values (101, 1015);
insert into sys_role_menu values (101, 1016);
insert into sys_role_menu values (101, 1017);
insert into sys_role_menu values (101, 1018);
insert into sys_role_menu values (101, 1019);
insert into sys_role_menu values (101, 1020);
insert into sys_role_menu values (101, 1021);
insert into sys_role_menu values (101, 1022);
insert into sys_role_menu values (101, 1023);
insert into sys_role_menu values (101, 1024);
insert into sys_role_menu values (101, 1025);
insert into sys_role_menu values (101, 1026);
insert into sys_role_menu values (101, 1027);
insert into sys_role_menu values (101, 1028);
insert into sys_role_menu values (101, 1029);
insert into sys_role_menu values (101, 1030);
insert into sys_role_menu values (101, 1031);
insert into sys_role_menu values (101, 1032);
insert into sys_role_menu values (101, 1033);
insert into sys_role_menu values (101, 1034);
insert into sys_role_menu values (101, 1035);
insert into sys_role_menu values (101, 1036);
insert into sys_role_menu values (101, 1037);
insert into sys_role_menu values (101, 1038);
insert into sys_role_menu values (101, 1039);
insert into sys_role_menu values (101, 1040);
insert into sys_role_menu values (101, 1041);
insert into sys_role_menu values (101, 1042);
insert into sys_role_menu values (101, 1043);
insert into sys_role_menu values (101, 1044);
insert into sys_role_menu values (101, 1045);
insert into sys_role_menu values (101, 1050);
insert into sys_role_menu values (101, 1061);
insert into sys_role_menu values (101, 1062);
insert into sys_role_menu values (101, 1063);
insert into sys_role_menu values (101, 1064);
insert into sys_role_menu values (101, 1065);
insert into sys_role_menu values (101, 1600);
insert into sys_role_menu values (101, 1601);
insert into sys_role_menu values (101, 1602);
insert into sys_role_menu values (101, 1603);
insert into sys_role_menu values (101, 1620);
insert into sys_role_menu values (101, 1621);
insert into sys_role_menu values (101, 1622);
insert into sys_role_menu values (101, 1623);

-- 1.10 字典类型（sys_dict_type；框架字典）
insert into sys_dict_type values(1, '000000', '用户性别', 'sys_user_sex',        201, 1, sysdate(), null, null, '用户性别列表');
insert into sys_dict_type values(2, '000000', '菜单状态', 'sys_show_hide',       201, 1, sysdate(), null, null, '菜单状态列表');
insert into sys_dict_type values(3, '000000', '系统开关', 'sys_normal_disable',  201, 1, sysdate(), null, null, '系统开关列表');
insert into sys_dict_type values(6, '000000', '系统是否', 'sys_yes_no',          201, 1, sysdate(), null, null, '系统是否列表');
insert into sys_dict_type values(7, '000000', '通知类型', 'sys_notice_type',     201, 1, sysdate(), null, null, '通知类型列表');
insert into sys_dict_type values(8, '000000', '通知状态', 'sys_notice_status',   201, 1, sysdate(), null, null, '通知状态列表');
insert into sys_dict_type values(9, '000000', '操作类型', 'sys_oper_type',       201, 1, sysdate(), null, null, '操作类型列表');
insert into sys_dict_type values(10, '000000', '系统状态', 'sys_common_status',  201, 1, sysdate(), null, null, '登录状态列表');
insert into sys_dict_type values(11, '000000', '授权类型', 'sys_grant_type',     201, 1, sysdate(), null, null, '认证授权类型');
insert into sys_dict_type values(12, '000000', '设备类型', 'sys_device_type',    201, 1, sysdate(), null, null, '客户端设备类型');

-- 1.11 字典数据（sys_dict_data；框架字典）
insert into sys_dict_data values(1, '000000', 1,  '男',       '0',       'sys_user_sex',        '',   '',        'Y', 201, 1, sysdate(), null, null, '性别男');
insert into sys_dict_data values(2, '000000', 2,  '女',       '1',       'sys_user_sex',        '',   '',        'N', 201, 1, sysdate(), null, null, '性别女');
insert into sys_dict_data values(3, '000000', 3,  '未知',     '2',       'sys_user_sex',        '',   '',        'N', 201, 1, sysdate(), null, null, '性别未知');
insert into sys_dict_data values(4, '000000', 1,  '显示',     '0',       'sys_show_hide',       '',   'primary', 'Y', 201, 1, sysdate(), null, null, '显示菜单');
insert into sys_dict_data values(5, '000000', 2,  '隐藏',     '1',       'sys_show_hide',       '',   'danger',  'N', 201, 1, sysdate(), null, null, '隐藏菜单');
insert into sys_dict_data values(6, '000000', 1,  '正常',     '0',       'sys_normal_disable',  '',   'primary', 'Y', 201, 1, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(7, '000000', 2,  '停用',     '1',       'sys_normal_disable',  '',   'danger',  'N', 201, 1, sysdate(), null, null, '停用状态');
insert into sys_dict_data values(12, '000000', 1,  '是',       'Y',       'sys_yes_no',          '',   'primary', 'Y', 201, 1, sysdate(), null, null, '系统默认是');
insert into sys_dict_data values(13, '000000', 2,  '否',       'N',       'sys_yes_no',          '',   'danger',  'N', 201, 1, sysdate(), null, null, '系统默认否');
insert into sys_dict_data values(14, '000000', 1,  '通知',     '1',       'sys_notice_type',     '',   'warning', 'Y', 201, 1, sysdate(), null, null, '通知');
insert into sys_dict_data values(15, '000000', 2,  '公告',     '2',       'sys_notice_type',     '',   'success', 'N', 201, 1, sysdate(), null, null, '公告');
insert into sys_dict_data values(16, '000000', 1,  '正常',     '0',       'sys_notice_status',   '',   'primary', 'Y', 201, 1, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(17, '000000', 2,  '关闭',     '1',       'sys_notice_status',   '',   'danger',  'N', 201, 1, sysdate(), null, null, '关闭状态');
insert into sys_dict_data values(29, '000000', 99, '其他',     '0',       'sys_oper_type',       '',   'info',    'N', 201, 1, sysdate(), null, null, '其他操作');
insert into sys_dict_data values(18, '000000', 1,  '新增',     '1',       'sys_oper_type',       '',   'info',    'N', 201, 1, sysdate(), null, null, '新增操作');
insert into sys_dict_data values(19, '000000', 2,  '修改',     '2',       'sys_oper_type',       '',   'info',    'N', 201, 1, sysdate(), null, null, '修改操作');
insert into sys_dict_data values(20, '000000', 3,  '删除',     '3',       'sys_oper_type',       '',   'danger',  'N', 201, 1, sysdate(), null, null, '删除操作');
insert into sys_dict_data values(21, '000000', 4,  '授权',     '4',       'sys_oper_type',       '',   'primary', 'N', 201, 1, sysdate(), null, null, '授权操作');
insert into sys_dict_data values(22, '000000', 5,  '导出',     '5',       'sys_oper_type',       '',   'warning', 'N', 201, 1, sysdate(), null, null, '导出操作');
insert into sys_dict_data values(23, '000000', 6,  '导入',     '6',       'sys_oper_type',       '',   'warning', 'N', 201, 1, sysdate(), null, null, '导入操作');
insert into sys_dict_data values(24, '000000', 7,  '强退',     '7',       'sys_oper_type',       '',   'danger',  'N', 201, 1, sysdate(), null, null, '强退操作');
insert into sys_dict_data values(25, '000000', 8,  '生成代码', '8',       'sys_oper_type',       '',   'warning', 'N', 201, 1, sysdate(), null, null, '生成操作');
insert into sys_dict_data values(26, '000000', 9,  '清空数据', '9',       'sys_oper_type',       '',   'danger',  'N', 201, 1, sysdate(), null, null, '清空操作');
insert into sys_dict_data values(27, '000000', 1,  '成功',     '0',       'sys_common_status',   '',   'primary', 'N', 201, 1, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(28, '000000', 2,  '失败',     '1',       'sys_common_status',   '',   'danger',  'N', 201, 1, sysdate(), null, null, '停用状态');
insert into sys_dict_data values(30, '000000', 0,  '密码认证', 'password',   'sys_grant_type',   'el-check-tag',   'default', 'N', 201, 1, sysdate(), null, null, '密码认证');
insert into sys_dict_data values(31, '000000', 0,  '短信认证', 'sms',        'sys_grant_type',   'el-check-tag',   'default', 'N', 201, 1, sysdate(), null, null, '短信认证');
insert into sys_dict_data values(32, '000000', 0,  '邮件认证', 'email',      'sys_grant_type',   'el-check-tag',   'default', 'N', 201, 1, sysdate(), null, null, '邮件认证');
insert into sys_dict_data values(33, '000000', 0,  '小程序认证', 'xcx',      'sys_grant_type',   'el-check-tag',   'default', 'N', 201, 1, sysdate(), null, null, '小程序认证');
insert into sys_dict_data values(34, '000000', 0,  '三方登录认证', 'social', 'sys_grant_type',   'el-check-tag',   'default', 'N', 201, 1, sysdate(), null, null, '三方登录认证');
insert into sys_dict_data values(35, '000000', 0,  'PC',    'pc',         'sys_device_type',     '',   'default', 'N', 201, 1, sysdate(), null, null, 'PC');
insert into sys_dict_data values(36, '000000', 0,  '安卓', 'android',     'sys_device_type',     '',   'default', 'N', 201, 1, sysdate(), null, null, '安卓');
insert into sys_dict_data values(37, '000000', 0,  'iOS', 'ios',          'sys_device_type',     '',   'default', 'N', 201, 1, sysdate(), null, null, 'iOS');
insert into sys_dict_data values(38, '000000', 0,  '小程序', 'xcx',       'sys_device_type',     '',   'default', 'N', 201, 1, sysdate(), null, null, '小程序');

-- 1.12 系统参数（sys_config；框架参数）
insert into sys_config values(1, '000000', '主框架页-默认皮肤样式名称',     'sys.index.skinName',            'skin-blue',     'Y', 201, 1, sysdate(), null, null, '蓝色 skin-blue、绿色 skin-green、紫色 skin-purple、红色 skin-red、黄色 skin-yellow' );
insert into sys_config values(2, '000000', '用户管理-账号初始密码',        'sys.user.initPassword',         '123456',        'Y', 201, 1, sysdate(), null, null, '初始化密码 123456' );
insert into sys_config values(3, '000000', '主框架页-侧边栏主题',          'sys.index.sideTheme',           'theme-dark',    'Y', 201, 1, sysdate(), null, null, '深色主题theme-dark，浅色主题theme-light' );
insert into sys_config values(5, '000000', '账号自助-是否开启用户注册功能',  'sys.account.registerUser',      'false',         'Y', 201, 1, sysdate(), null, null, '是否开启注册用户功能（true开启，false关闭）');
insert into sys_config values(11, '000000', 'OSS预览列表资源开关',         'sys.oss.previewListResource',   'true',          'Y', 201, 1, sysdate(), null, null, 'true:开启, false:关闭');

-- 1.13 OSS 配置（sys_oss_config）
insert into sys_oss_config values (1, '000000', 'minio',  'beida_servey',            'beida_servey123',        'beida_servey',             '', '127.0.0.1:9000',                '','N', '',             '1' ,'0', '', 201, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (2, '000000', 'qiniu',  'XXXXXXXXXXXXXXX',  'XXXXXXXXXXXXXXX', 'beida_servey',             '', 's3-cn-north-1.qiniucs.com',     '','N', '',             '1' ,'1', '', 201, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (3, '000000', 'aliyun', 'XXXXXXXXXXXXXXX',  'XXXXXXXXXXXXXXX', 'beida_servey',             '', 'oss-cn-beijing.aliyuncs.com',   '','N', '',             '1' ,'1', '', 201, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (4, '000000', 'qcloud', 'XXXXXXXXXXXXXXX',  'XXXXXXXXXXXXXXX', '1240000000',  '', 'cos.ap-beijing.myqcloud.com',   '','N', 'ap-beijing',   '1' ,'1', '', 201, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (5, '000000', 'image',  'beida_servey',            'beida_servey123',        'beida_servey',             'image', '127.0.0.1:9000',           '','N', '',             '1' ,'1', '', 201, 1, sysdate(), 1, sysdate(), null);

-- 1.14 客户端（sys_client）
insert into sys_client values (1, 'e5cd7e4891bf95d1d19206ce24a7b32e', 'pc', 'pc123', 'password,social', 'pc', 1800, 604800, 0, 0, 201, 1, sysdate(), 1, sysdate());
insert into sys_client values (2, '428a8310cd442757ae699df5d894f051', 'app', 'app123', 'password,sms,social', 'android', 1800, 604800, 0, 0, 201, 1, sysdate(), 1, sysdate());


-- ------------------------------------------------------------
-- 2. 业务字典类型与字典数据（sys_dict_type / sys_dict_data；survey_* 编码 1001+）
-- ------------------------------------------------------------
insert into sys_dict_type values (1001, '000000', '满意度问卷类型', 'survey_type', 201, 1, now(), null, null, '问卷类型');
insert into sys_dict_data values (1001, '000000', 0, '门诊', '1', 'survey_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1002, '000000', 1, '住院', '2', 'survey_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1003, '000000', 2, '职工', '3', 'survey_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1004, '000000', 3, '职能部门', '4', 'survey_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1005, '000000', 4, '医技部门', '5', 'survey_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1006, '000000', 5, '其他', '6', 'survey_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1002, '000000', '问卷题型', 'survey_question_type', 201, 1, now(), null, null, '0-10 基线题型（展示映射，后端枚举为准）');
insert into sys_dict_data values (1007, '000000', 0, '单选题', '0', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1008, '000000', 1, '多选题', '1', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1009, '000000', 2, '评分题', '2', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1010, '000000', 3, '长文本题', '3', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1011, '000000', 4, '下拉题', '4', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1012, '000000', 5, '短文本题', '5', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1013, '000000', 6, '多空填空题', '6', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1014, '000000', 7, '矩阵题', '7', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1015, '000000', 8, '级联题', '8', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1016, '000000', 9, '排序题', '9', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1017, '000000', 10, '文件上传题', '10', 'survey_question_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1003, '000000', '模板分类', 'survey_template_category', 201, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1018, '000000', 0, '门诊满意度', '1', 'survey_template_category', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1019, '000000', 1, '住院满意度', '2', 'survey_template_category', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1020, '000000', 2, '职工满意度', '3', 'survey_template_category', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1021, '000000', 3, '医技部门', '4', 'survey_template_category', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1022, '000000', 4, '其他', '5', 'survey_template_category', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1004, '000000', '模板标签', 'survey_template_tag', 201, 1, now(), null, null, '标签由管理端维护（不预置数据）');
insert into sys_dict_type values (1005, '000000', '匿名档', 'survey_anonymity_level', 201, 1, now(), null, null, '1 完全匿名 2 半匿名 3 可追溯实名');
insert into sys_dict_data values (1023, '000000', 0, '完全匿名', '1', 'survey_anonymity_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1024, '000000', 1, '半匿名', '2', 'survey_anonymity_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1025, '000000', 2, '可追溯实名', '3', 'survey_anonymity_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1006, '000000', '回收池', 'survey_answer_pool', 201, 1, now(), null, null, '1 匿名池 2 实名池');
insert into sys_dict_data values (1026, '000000', 0, '匿名池', '1', 'survey_answer_pool', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1027, '000000', 1, '实名池', '2', 'survey_answer_pool', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1007, '000000', '答卷无效原因', 'survey_validity_reason', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1028, '000000', 0, '作答时长过短', 'TOO_FAST', 'survey_validity_reason', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1029, '000000', 1, '必答缺失（导入/兜底）', 'REQUIRED_MISSING', 'survey_validity_reason', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1008, '000000', '逻辑规则类型', 'survey_logic_rule_type', 201, 1, now(), null, null, '优先级：跳题 > 选项关联 > 题目关联');
insert into sys_dict_data values (1030, '000000', 0, '跳题', '1', 'survey_logic_rule_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1031, '000000', 1, '选项关联', '2', 'survey_logic_rule_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1032, '000000', 2, '题目关联', '3', 'survey_logic_rule_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1009, '000000', '回收渠道', 'survey_channel_code', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1033, '000000', 0, '微信公众号', 'WECHAT_MP', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1034, '000000', 1, '短信', 'SMS', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1035, '000000', 2, '企业微信', 'WECOM', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1036, '000000', 3, '支付宝生活号', 'ALIPAY', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1037, '000000', 4, '二维码', 'H5_QR', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1038, '000000', 5, 'H5 链接', 'H5_LINK', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1039, '000000', 6, '网页嵌入', 'EMBED', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1040, '000000', 7, '系统对接', 'SYSTEM_EMBED', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1041, '000000', 8, '办文办会待办', 'OA_TODO', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1042, '000000', 9, '站内消息', 'IN_APP', 'survey_channel_code', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1010, '000000', '投放任务状态', 'survey_delivery_status', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1043, '000000', 0, '草稿', '0', 'survey_delivery_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1044, '000000', 1, '待生效', '1', 'survey_delivery_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1045, '000000', 2, '投放中', '2', 'survey_delivery_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1046, '000000', 3, '已停止', '3', 'survey_delivery_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1047, '000000', 4, '已达标', '4', 'survey_delivery_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1048, '000000', 5, '已结束', '5', 'survey_delivery_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1049, '000000', 6, '已取消', '9', 'survey_delivery_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1011, '000000', '投放周期类型', 'survey_delivery_period_type', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1050, '000000', 0, '长期', '1', 'survey_delivery_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1051, '000000', 1, '一次性', '2', 'survey_delivery_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1052, '000000', 2, '周期', '3', 'survey_delivery_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1012, '000000', '业务触发事件', 'survey_trigger_event', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1053, '000000', 0, '就诊结束', 'VISIT_END', 'survey_trigger_event', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1054, '000000', 1, '出院结算', 'DISCHARGE_SETTLE', 'survey_trigger_event', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1055, '000000', 2, '体检报告出具', 'CHECKUP_REPORT', 'survey_trigger_event', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1056, '000000', 3, '工单闭环', 'TICKET_CLOSED', 'survey_trigger_event', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1057, '000000', 4, '样本达标', 'SAMPLE_REACHED', 'survey_trigger_event', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1058, '000000', 5, '问卷提交', 'SURVEY_SUBMIT', 'survey_trigger_event', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1013, '000000', '工单类型', 'survey_ticket_type', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1059, '000000', 0, '整改工单', '1', 'survey_ticket_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1060, '000000', 1, '通知工单', '2', 'survey_ticket_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1014, '000000', '工单状态', 'survey_ticket_status', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1061, '000000', 0, '初始', '0', 'survey_ticket_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1062, '000000', 1, '整改中', '1', 'survey_ticket_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1063, '000000', 2, '闭环审批中', '2', 'survey_ticket_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1064, '000000', 3, '退回', '3', 'survey_ticket_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1065, '000000', 4, '已闭环', '4', 'survey_ticket_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1066, '000000', 5, '作废', '9', 'survey_ticket_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1015, '000000', '工单来源', 'survey_ticket_source', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1067, '000000', 0, '手工创建', '1', 'survey_ticket_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1068, '000000', 1, '旅程分析', '2', 'survey_ticket_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1069, '000000', 2, 'AI 文本分析', '3', 'survey_ticket_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1070, '000000', 3, '差评答卷', '4', 'survey_ticket_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1071, '000000', 4, 'AI 智能报告', '5', 'survey_ticket_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1072, '000000', 5, '复测未达标（复发工单）', '6', 'survey_ticket_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1073, '000000', 6, '系统通知', '7', 'survey_ticket_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1016, '000000', '表扬类型', 'survey_praise_type', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1074, '000000', 0, '感谢信', '1', 'survey_praise_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1075, '000000', 1, '锦旗', '2', 'survey_praise_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1076, '000000', 2, '退红包', '3', 'survey_praise_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1077, '000000', 3, '口头表扬', '4', 'survey_praise_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1078, '000000', 4, '线上表扬', '5', 'survey_praise_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1017, '000000', '表扬来源', 'survey_praise_source', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1079, '000000', 0, '线上归集', '1', 'survey_praise_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1080, '000000', 1, '线下登记', '2', 'survey_praise_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1018, '000000', '报告分析类型', 'survey_report_analysis_type', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1081, '000000', 0, '患者', '1', 'survey_report_analysis_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1082, '000000', 1, '门诊', '2', 'survey_report_analysis_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1083, '000000', 2, '住院', '3', 'survey_report_analysis_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1084, '000000', 3, '职工', '4', 'survey_report_analysis_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1085, '000000', 4, '职能部门', '5', 'survey_report_analysis_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1086, '000000', 5, '医技部门', '6', 'survey_report_analysis_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1019, '000000', '报告周期类型', 'survey_report_period_type', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1087, '000000', 0, '月报', '1', 'survey_report_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1088, '000000', 1, '季报', '2', 'survey_report_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1089, '000000', 2, '年报', '3', 'survey_report_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1020, '000000', '外部导入来源', 'survey_import_source', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1090, '000000', 0, '国考', '1', 'survey_import_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1091, '000000', 1, '深圳市考', '2', 'survey_import_source', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1021, '000000', '外部导入周期', 'survey_import_period_type', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1092, '000000', 0, '月度', '1', 'survey_import_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1093, '000000', 1, '季度', '2', 'survey_import_period_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1022, '000000', '收集周期', 'survey_collect_cycle', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1094, '000000', 0, '周', '1', 'survey_collect_cycle', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1095, '000000', 1, '月', '2', 'survey_collect_cycle', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1096, '000000', 2, '季', '3', 'survey_collect_cycle', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1097, '000000', 3, '年', '4', 'survey_collect_cycle', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1023, '000000', '人群标签', 'survey_crowd_tag', 201, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1098, '000000', 0, '门诊患者', '1', 'survey_crowd_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1099, '000000', 1, '住院患者', '2', 'survey_crowd_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1100, '000000', 2, '职工', '3', 'survey_crowd_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1024, '000000', '痛点标签', 'survey_pain_tag', 201, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1101, '000000', 0, '候诊时间长', '1', 'survey_pain_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1102, '000000', 1, '服务态度', '2', 'survey_pain_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1103, '000000', 2, '就医环境', '3', 'survey_pain_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1104, '000000', 3, '流程繁琐', '4', 'survey_pain_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1105, '000000', 4, '沟通不足', '5', 'survey_pain_tag', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1025, '000000', '满意度等级', 'survey_satisfaction_level', 201, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1106, '000000', 0, '非常满意', '1', 'survey_satisfaction_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1107, '000000', 1, '满意', '2', 'survey_satisfaction_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1108, '000000', 2, '一般', '3', 'survey_satisfaction_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1109, '000000', 3, '不满意', '4', 'survey_satisfaction_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1110, '000000', 4, '非常不满意', '5', 'survey_satisfaction_level', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1026, '000000', '触发规则启停', 'survey_trigger_rule_status', 201, 1, now(), null, null, '0 停用 1 启用');
insert into sys_dict_data values (1111, '000000', 0, '停用', '0', 'survey_trigger_rule_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1112, '000000', 1, '启用', '1', 'survey_trigger_rule_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1027, '000000', '语言类型', 'survey_lang', 201, 1, now(), null, null, '语言类型枚举SurveyLangEnum（仅追加）;0简体中文 1繁体中文 2英文 3韩文 4日文;BCP-47别名归一化仅用于Accept-Language/Excel导出列，见《题目架构设计》§2.6');
insert into sys_dict_data values (1113, '000000', 0, '简体中文', '0', 'survey_lang', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1114, '000000', 1, '繁體中文', '1', 'survey_lang', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1115, '000000', 2, 'English', '2', 'survey_lang', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1116, '000000', 3, '한국어', '3', 'survey_lang', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1117, '000000', 4, '日本語', '4', 'survey_lang', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1028, '000000', '翻译文本归属', 'survey_text_biz_type', 201, 1, now(), null, null, 'survey_text.biz_type存1/2/6/7/8;3/4/5题目题干/标题/选项为接口层统一视图（数据源survey_question_text）');
insert into sys_dict_data values (1118, '000000', 0, '问卷标题', '1', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1119, '000000', 1, '问卷说明', '2', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1120, '000000', 2, '题目题干', '3', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '接口层视图:数据来自survey_question_text(field=question_text)');
insert into sys_dict_data values (1121, '000000', 3, '题目标题', '4', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '接口层视图:数据来自survey_question_text(field=question_title)');
insert into sys_dict_data values (1122, '000000', 4, '选项 label', '5', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '接口层视图:数据来自survey_question_text(field=label)');
insert into sys_dict_data values (1123, '000000', 5, '提示语', '6', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '版本级reminder_text;接口层另合成survey_question_text的fill_hint/schema_label');
insert into sys_dict_data values (1124, '000000', 6, '按钮/界面文案', '7', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1125, '000000', 7, '结束页文案', '8', 'survey_text_biz_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1029, '000000', '翻译文本状态', 'survey_text_translate_status', 201, 1, now(), null, null, 'survey_text/survey_question_text.translate_status;仅2人工确认且text非空有效下发');
insert into sys_dict_data values (1126, '000000', 0, '待翻译', '0', 'survey_text_translate_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1127, '000000', 1, '机器初稿', '1', 'survey_text_translate_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1128, '000000', 2, '人工确认', '2', 'survey_text_translate_status', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_type values (1030, '000000', '题目译文字段', 'survey_question_text_field', 201, 1, now(), null, null, 'survey_question_text.field（题目库级多语言译文）');
insert into sys_dict_data values (1129, '000000', 0, '题目标题', 'question_title', 'survey_question_text_field', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1130, '000000', 1, '题目题干', 'question_text', 'survey_question_text_field', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1131, '000000', 2, '填写提示', 'fill_hint', 'survey_question_text_field', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1132, '000000', 3, '选项文案', 'label', 'survey_question_text_field', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1133, '000000', 4, '题型契约文案', 'schema_label', 'survey_question_text_field', '', 'default', 'N', 201, 1, now(), null, null, '评分labels/多空subKey/矩阵行列标签等options_schema内文案');
insert into sys_dict_type values (1031, '000000', '评分题量表模式', 'survey_rating_mode', 201, 1, now(), null, null, 'question.rating_mode（仅question_type=2评分题；展示映射，后端枚举为准）');
insert into sys_dict_data values (1134, '000000', 0, '数值量表', '0', 'survey_rating_mode', '', 'default', 'N', 201, 1, now(), null, null, 'options_schema内min/max/step/labels');
insert into sys_dict_data values (1135, '000000', 1, '选项量表', '1', 'survey_rating_mode', '', 'default', 'N', 201, 1, now(), null, null, 'options每项带score，不同选项不同分值');
insert into sys_dict_type values (1032, '000000', '就诊类型', 'survey_visit_type', 201, 1, now(), null, null, 'survey_answer.visit_type（1门诊 2急诊 3住院 4体检 5其他；展示映射，后端校验为准）');
insert into sys_dict_data values (1136, '000000', 0, '门诊', '1', 'survey_visit_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1137, '000000', 1, '急诊', '2', 'survey_visit_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1138, '000000', 2, '住院', '3', 'survey_visit_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1139, '000000', 3, '体检', '4', 'survey_visit_type', '', 'default', 'N', 201, 1, now(), null, null, '');
insert into sys_dict_data values (1140, '000000', 4, '其他', '5', 'survey_visit_type', '', 'default', 'N', 201, 1, now(), null, null, '');

-- ------------------------------------------------------------
-- 3. 业务角色预置（sys_role 101-103；默认三档）
-- ------------------------------------------------------------
insert into sys_role values (101, '000000', '院级管理员', 'hospital_admin', 10, '1', 1, 1, '0', '0', 201, 1, now(), null, null, '满意度平台-院级管理员（全院数据+系统设置）');
insert into sys_role values (102, '000000', '科室领导',   'dept_leader',   11, '4', 1, 1, '0', '0', 201, 1, now(), null, null, '满意度平台-科室领导（本部门及以下）');
insert into sys_role values (103, '000000', '科室接口人', 'dept_contact',  12, '5', 1, 1, '0', '0', 201, 1, now(), null, null, '满意度平台-科室接口人（本人创建+本科室业务）');

-- ------------------------------------------------------------
-- 3.1 默认审批流程（survey_approval_flow）
--    逻辑说明（《满意度问卷系统设计》§3.5.1、§3.5.3）：
--      提交人与当前层级审批人（角色+机构范围/指定审批人匹配）为同一人时，该层级默认通过（不阻断提交）：
--      一级提示「提交人与科室领导为同一人，科室审批默认通过。」→ 自动进入院级管理员节点；
--      二级提示「提交人与{角色名}为同一人，{角色名}审批默认通过」（{角色名}取 sys_role.role_name，如院级管理员）→ 默认通过；
--      自动通过任务落 status=1、assignee=提交人、act_time=提交时间、comment_=提示语；末级也自动通过则同事务完成版本生效
--    初始化口径：1 行全局默认（dept_id 为空）+ 按 sys_dept 组织架构 59 个部门节点各 1 行（dept_id 100-260）
-- ------------------------------------------------------------
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (1, null, null, 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (2, 100, '北大医院', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (3, 101, '职能科室', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (4, 201, '医院办公室', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (5, 202, '党办', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (6, 203, '工会', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (7, 204, '团委', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (8, 205, '医务部', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (9, 102, '临床科室', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (10, 211, '消化内科（含内镜室）', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (11, 212, '儿科（含新生儿科）', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (12, 213, '耳鼻咽喉科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (13, 214, '放射治疗科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (14, 215, '风湿免疫科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (15, 216, '妇产中心', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (16, 217, '肝胆胰外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (17, 218, '感染性疾病科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (18, 219, '骨关节科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (19, 220, '呼吸与危重症医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (20, 221, '急诊科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (21, 222, '脊柱外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (22, 223, '康复医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (23, 224, '口腔医学中心', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (24, 225, '泌尿外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (25, 226, '内分泌科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (26, 227, '皮肤性病科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (27, 228, '全科医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (28, 229, '乳腺甲状腺外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (29, 230, '神经内科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (30, 231, '神经外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (31, 232, '肾内科（含血液透析室）', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (32, 233, '生殖医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (33, 234, '手足与血管外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (34, 235, '特诊老年科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (35, 236, '疼痛科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (36, 237, '微创介入科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (37, 238, '胃肠外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (38, 239, '显微淋巴外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (39, 240, '心血管内科二病区', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (40, 241, '心血管内科一病区', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (41, 242, '心血管外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (42, 243, '胸外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (43, 244, '血液内科（含血液日间与移植病房）', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (44, 245, '眼科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (45, 246, '运动医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (46, 247, '整形外科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (47, 248, '中医科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (48, 249, '肿瘤内科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (49, 250, '重症医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (50, 103, '医技科室', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (51, 251, '超声介入病房', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (52, 252, '核医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (53, 253, '药学部', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (54, 254, '超声医学科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (55, 255, '医学检验科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (56, 256, '病理科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (57, 257, '输血科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (58, 258, '手术室', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (59, 259, '医学影像科', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (60, 260, '消毒供应室', 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);

-- ------------------------------------------------------------
-- 4. 业务菜单与权限码（sys_menu 2000-2168；对应 §5.2 全部权限码）
--    目录 2000；菜单 2001-2022；按钮 2101-2168
-- ------------------------------------------------------------
insert into sys_menu values (2000, '满意度调查', 0, 5, 'survey', null, '', 1, 0, 'M', '0', '0', null, 'star', 201, 1, now(), null, null, '');
insert into sys_menu values (2001, '工作台', 2000, 1, 'workbench', 'survey/workbench/index', '', 1, 0, 'C', '0', '0', 'survey:workbench:view', 'dashboard', 201, 1, now(), null, null, '');
insert into sys_menu values (2002, '问卷模板', 2000, 2, 'template', 'survey/template/index', '', 1, 0, 'C', '0', '0', 'survey:template:list', 'documentation', 201, 1, now(), null, null, '');
insert into sys_menu values (2101, '新增模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2102, '修改模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2103, '删除模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2104, '启停模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:enable', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2105, '引用模板生成问卷', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:use', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2003, '问卷管理', 2000, 3, 'manage', 'survey/manage/index', '', 1, 0, 'C', '0', '0', 'survey:manage:list', 'form', 201, 1, now(), null, null, '');
insert into sys_menu values (2106, '新增问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2107, '编辑问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2108, '删除问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2109, '新建版本', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:version', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2110, '下线问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:offline', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2004, '审批中心', 2000, 4, 'approval', 'survey/approval/index', '', 1, 0, 'C', '0', '0', 'survey:approval:list', 'checkbox', 201, 1, now(), null, null, '');
insert into sys_menu values (2111, '审批通过', 2004, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval:approve', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2112, '审批驳回', 2004, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval:reject', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2113, '撤回审批', 2004, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval:cancel', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2005, '审批流程设置', 2000, 5, 'flow', 'survey/flow/index', '', 1, 0, 'C', '0', '0', 'survey:flow:list', 'tree', 201, 1, now(), null, null, '');
insert into sys_menu values (2114, '新增审批流程', 2005, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:flow:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2115, '编辑审批流程', 2005, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:flow:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2116, '删除审批流程', 2005, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:flow:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2006, '问卷回收站', 2000, 6, 'recycle', 'survey/recycle/index', '', 1, 0, 'C', '0', '0', 'survey:recycle:list', 'delete', 201, 1, now(), null, null, '');
insert into sys_menu values (2117, '恢复问卷', 2006, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:recycle:restore', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2118, '彻底删除', 2006, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:recycle:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2007, '投放管理', 2000, 7, 'delivery', 'survey/delivery/index', '', 1, 0, 'C', '0', '0', 'survey:delivery:list', 'guide', 201, 1, now(), null, null, '');
insert into sys_menu values (2119, '新增投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2120, '编辑投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2121, '取消投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2122, '开始投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:start', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2123, '停止投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:stop', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2124, '手动下发', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:trigger', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2125, '生成链接/二维码', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:link', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2126, '短信下发', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:sms', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2127, '待办下发', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:todo', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2008, '渠道承载', 2000, 8, 'channel', 'survey/channel/index', '', 1, 0, 'C', '0', '0', 'survey:channel:list', 'link', 201, 1, now(), null, null, '');
insert into sys_menu values (2128, '配置渠道承载', 2008, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:channel:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2009, '答卷回收', 2000, 9, 'answer', 'survey/answer/index', '', 1, 0, 'C', '0', '0', 'survey:answer:list', 'list', 201, 1, now(), null, null, '');
insert into sys_menu values (2129, '查看答卷详情', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:detail', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2130, '导出答卷', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:export', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2131, '标记已处理', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2132, '查看原始业务ID', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:raw', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2010, '统计分析', 2000, 10, 'stat', 'survey/stat/index', '', 1, 0, 'C', '0', '0', 'survey:stat:view', 'chart', 201, 1, now(), null, null, '');
insert into sys_menu values (2011, '多维分析', 2000, 11, 'analysis', 'survey/analysis/index', '', 1, 0, 'C', '0', '0', 'survey:analysis:view', 'chart', 201, 1, now(), null, null, '');
insert into sys_menu values (2012, 'AI 文本分析', 2000, 12, 'analysis-text', 'survey/analysis-text/index', '', 1, 0, 'C', '0', '0', 'survey:analysis:text', 'documentation', 201, 1, now(), null, null, '');
insert into sys_menu values (2133, '重新分析', 2012, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:analysis:text:reanalyze', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2013, '指标管理', 2000, 13, 'metric', 'survey/metric/index', '', 1, 0, 'C', '0', '0', 'survey:metric:list', 'edit', 201, 1, now(), null, null, '');
insert into sys_menu values (2134, '新增指标', 2013, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:metric:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2135, '编辑指标', 2013, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:metric:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2136, '删除指标', 2013, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:metric:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2014, 'BI 自定义报表', 2000, 14, 'bi', 'survey/bi/index', '', 1, 0, 'C', '0', '0', 'survey:bi:list', 'chart', 201, 1, now(), null, null, '');
insert into sys_menu values (2137, '新增看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2138, '编辑看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2139, '删除看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2140, '分享看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:share', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2141, '推送看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:push', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2015, '旅程分析', 2000, 15, 'journey', 'survey/journey/index', '', 1, 0, 'C', '0', '0', 'survey:journey:list', 'nested', 201, 1, now(), null, null, '');
insert into sys_menu values (2142, '新增旅程', 2015, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:journey:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2143, '编辑旅程', 2015, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:journey:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2144, '删除旅程', 2015, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:journey:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2016, '数据导入', 2000, 16, 'import', 'survey/import/index', '', 1, 0, 'C', '0', '0', 'survey:import:list', 'upload', 201, 1, now(), null, null, '');
insert into sys_menu values (2145, '导入数据', 2016, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:import:import', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2146, '删除批次', 2016, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:import:remove', '#', 201, 1, now(), null, null, '');
-- 运营驾驶舱：菜单行承载科室级权限码（院级管理员 101 与科室领导 102 共享路由），全院驾驶舱按钮仅院级管理员（§3.10 / §6.2.1）
insert into sys_menu values (2017, '运营驾驶舱', 2000, 17, 'cockpit', 'survey/cockpit/index', '', 1, 0, 'C', '0', '0', 'survey:cockpit:dept', 'monitor', 201, 1, now(), null, null, '');
insert into sys_menu values (2147, '全院驾驶舱', 2017, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:cockpit:view', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2018, 'AI 智能报告', 2000, 18, 'report', 'survey/report/index', '', 1, 0, 'C', '0', '0', 'survey:report:list', 'documentation', 201, 1, now(), null, null, '');
insert into sys_menu values (2148, '生成报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:generate', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2149, '修正报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2150, '删除报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:remove', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2151, '导出报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:export', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2019, '工单管理', 2000, 19, 'ticket', 'survey/ticket/index', '', 1, 0, 'C', '0', '0', 'survey:ticket:list', 'clipboard', 201, 1, now(), null, null, '');
insert into sys_menu values (2152, '手工建单', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2153, '编辑工单', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2154, '闭环审批通过', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:approve', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2155, '闭环审批驳回', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:reject', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2156, '已阅办结', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:read', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2157, '触发规则维护', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:rule', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2020, '表扬管理', 2000, 20, 'praise', 'survey/praise/index', '', 1, 0, 'C', '0', '0', 'survey:praise:list', 'star', 201, 1, now(), null, null, '');
insert into sys_menu values (2158, '表扬统计', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:stats', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2159, '录入表扬', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:add', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2160, '编辑表扬', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2161, '删除表扬', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:remove', '#', 201, 1, now(), null, null, '');
-- 调研对象中心：菜单行承载员工档案只读权限码（科室领导仅员工档案本科室只读），患者档案按钮仅院级管理员（§3.13 / §6.2.1）
insert into sys_menu values (2021, '调研对象中心', 2000, 21, 'object', 'survey/object/index', '', 1, 0, 'C', '0', '0', 'survey:object:employee:list', 'peoples', 201, 1, now(), null, null, '');
insert into sys_menu values (2162, '联系人维护', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:contact:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2163, '联系人组维护', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:group:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2164, '自定义字段维护', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:field:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2165, '患者档案', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:patient:list', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2166, '员工导入', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:employee:import', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2022, '集成与开放', 2000, 22, 'integration', 'survey/integration/index', '', 1, 0, 'C', '0', '0', 'survey:integration:list', 'tool', 201, 1, now(), null, null, '');
insert into sys_menu values (2167, '编辑集成配置', 2022, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:integration:edit', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2168, '测试/模拟', 2022, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:integration:test', '#', 201, 1, now(), null, null, '');

-- ------------------------------------------------------------
-- 5. 业务角色-菜单授权（sys_role_menu 101-103；按 §6.2.1 权限矩阵预置，可在角色管理调整）
--    hospital_admin：全部业务菜单与按钮（+ 系统管理框架菜单见 1.9）
--    dept_leader / dept_contact：按矩阵预置菜单与按钮；矩阵中"需授权"项默认不预置
-- ------------------------------------------------------------
insert into sys_role_menu values (101, 2000);
insert into sys_role_menu values (101, 2001);
insert into sys_role_menu values (101, 2002);
insert into sys_role_menu values (101, 2101);
insert into sys_role_menu values (101, 2102);
insert into sys_role_menu values (101, 2103);
insert into sys_role_menu values (101, 2104);
insert into sys_role_menu values (101, 2105);
insert into sys_role_menu values (101, 2003);
insert into sys_role_menu values (101, 2106);
insert into sys_role_menu values (101, 2107);
insert into sys_role_menu values (101, 2108);
insert into sys_role_menu values (101, 2109);
insert into sys_role_menu values (101, 2110);
insert into sys_role_menu values (101, 2004);
insert into sys_role_menu values (101, 2111);
insert into sys_role_menu values (101, 2112);
insert into sys_role_menu values (101, 2113);
insert into sys_role_menu values (101, 2005);
insert into sys_role_menu values (101, 2114);
insert into sys_role_menu values (101, 2115);
insert into sys_role_menu values (101, 2116);
insert into sys_role_menu values (101, 2006);
insert into sys_role_menu values (101, 2117);
insert into sys_role_menu values (101, 2118);
insert into sys_role_menu values (101, 2007);
insert into sys_role_menu values (101, 2119);
insert into sys_role_menu values (101, 2120);
insert into sys_role_menu values (101, 2121);
insert into sys_role_menu values (101, 2122);
insert into sys_role_menu values (101, 2123);
insert into sys_role_menu values (101, 2124);
insert into sys_role_menu values (101, 2125);
insert into sys_role_menu values (101, 2126);
insert into sys_role_menu values (101, 2127);
insert into sys_role_menu values (101, 2008);
insert into sys_role_menu values (101, 2128);
insert into sys_role_menu values (101, 2009);
insert into sys_role_menu values (101, 2129);
insert into sys_role_menu values (101, 2130);
insert into sys_role_menu values (101, 2131);
insert into sys_role_menu values (101, 2132);
insert into sys_role_menu values (101, 2010);
insert into sys_role_menu values (101, 2011);
insert into sys_role_menu values (101, 2012);
insert into sys_role_menu values (101, 2133);
insert into sys_role_menu values (101, 2013);
insert into sys_role_menu values (101, 2134);
insert into sys_role_menu values (101, 2135);
insert into sys_role_menu values (101, 2136);
insert into sys_role_menu values (101, 2014);
insert into sys_role_menu values (101, 2137);
insert into sys_role_menu values (101, 2138);
insert into sys_role_menu values (101, 2139);
insert into sys_role_menu values (101, 2140);
insert into sys_role_menu values (101, 2141);
insert into sys_role_menu values (101, 2015);
insert into sys_role_menu values (101, 2142);
insert into sys_role_menu values (101, 2143);
insert into sys_role_menu values (101, 2144);
insert into sys_role_menu values (101, 2016);
insert into sys_role_menu values (101, 2145);
insert into sys_role_menu values (101, 2146);
insert into sys_role_menu values (101, 2017);
insert into sys_role_menu values (101, 2147);
insert into sys_role_menu values (101, 2018);
insert into sys_role_menu values (101, 2148);
insert into sys_role_menu values (101, 2149);
insert into sys_role_menu values (101, 2150);
insert into sys_role_menu values (101, 2151);
insert into sys_role_menu values (101, 2019);
insert into sys_role_menu values (101, 2152);
insert into sys_role_menu values (101, 2153);
insert into sys_role_menu values (101, 2154);
insert into sys_role_menu values (101, 2155);
insert into sys_role_menu values (101, 2156);
insert into sys_role_menu values (101, 2157);
insert into sys_role_menu values (101, 2020);
insert into sys_role_menu values (101, 2158);
insert into sys_role_menu values (101, 2159);
insert into sys_role_menu values (101, 2160);
insert into sys_role_menu values (101, 2161);
insert into sys_role_menu values (101, 2021);
insert into sys_role_menu values (101, 2162);
insert into sys_role_menu values (101, 2163);
insert into sys_role_menu values (101, 2164);
insert into sys_role_menu values (101, 2165);
insert into sys_role_menu values (101, 2166);
insert into sys_role_menu values (101, 2022);
insert into sys_role_menu values (101, 2167);
insert into sys_role_menu values (101, 2168);

-- dept_leader（102）：§6.2.1 权限矩阵 — 本科室及以下（20 菜单 + 29 按钮）
--   菜单：工作台/模板/问卷管理/审批中心/回收站/投放/渠道承载(只读)/答卷回收/统计/多维/文本分析/指标(只读)/BI(只读)/旅程(只读)/运营驾驶舱(科室级)/报告(查看)/工单/表扬/调研对象中心(员工档案只读)
--   按钮：模板 5、问卷 4（无删除）、审批 3（含撤回）、投放 9、答卷 2、工单 4（建单/编辑/一二级审批）、表扬 2
insert into sys_role_menu values (102, 2000);
insert into sys_role_menu values (102, 2001);
insert into sys_role_menu values (102, 2002);
insert into sys_role_menu values (102, 2101);
insert into sys_role_menu values (102, 2102);
insert into sys_role_menu values (102, 2103);
insert into sys_role_menu values (102, 2104);
insert into sys_role_menu values (102, 2105);
insert into sys_role_menu values (102, 2003);
insert into sys_role_menu values (102, 2106);
insert into sys_role_menu values (102, 2107);
insert into sys_role_menu values (102, 2109);
insert into sys_role_menu values (102, 2110);
insert into sys_role_menu values (102, 2004);
insert into sys_role_menu values (102, 2111);
insert into sys_role_menu values (102, 2112);
insert into sys_role_menu values (102, 2113);
insert into sys_role_menu values (102, 2006);
insert into sys_role_menu values (102, 2007);
insert into sys_role_menu values (102, 2119);
insert into sys_role_menu values (102, 2120);
insert into sys_role_menu values (102, 2121);
insert into sys_role_menu values (102, 2122);
insert into sys_role_menu values (102, 2123);
insert into sys_role_menu values (102, 2124);
insert into sys_role_menu values (102, 2125);
insert into sys_role_menu values (102, 2126);
insert into sys_role_menu values (102, 2127);
insert into sys_role_menu values (102, 2008);
insert into sys_role_menu values (102, 2009);
insert into sys_role_menu values (102, 2129);
insert into sys_role_menu values (102, 2130);
insert into sys_role_menu values (102, 2010);
insert into sys_role_menu values (102, 2011);
insert into sys_role_menu values (102, 2012);
insert into sys_role_menu values (102, 2013);
insert into sys_role_menu values (102, 2014);
insert into sys_role_menu values (102, 2015);
insert into sys_role_menu values (102, 2017);
insert into sys_role_menu values (102, 2018);
insert into sys_role_menu values (102, 2019);
insert into sys_role_menu values (102, 2152);
insert into sys_role_menu values (102, 2153);
insert into sys_role_menu values (102, 2154);
insert into sys_role_menu values (102, 2155);
insert into sys_role_menu values (102, 2020);
insert into sys_role_menu values (102, 2158);
insert into sys_role_menu values (102, 2159);
insert into sys_role_menu values (102, 2021);

-- dept_contact（103）：§6.2.1 权限矩阵 — 本人创建 + 本科室（10 菜单 + 21 按钮）
--   菜单：工作台/模板(只读引用)/问卷管理/审批中心/回收站/投放/答卷回收/工单/表扬
--   按钮：模板引用 1、问卷 4（新增/编辑/升版/下线）、审批撤回 1、投放 9、答卷 2、工单 2（编辑+已阅）、表扬 2
--   "需授权"项（模板新建/编辑/启停/删除、手工建单）默认不预置
insert into sys_role_menu values (103, 2000);
insert into sys_role_menu values (103, 2001);
insert into sys_role_menu values (103, 2002);
insert into sys_role_menu values (103, 2105);
insert into sys_role_menu values (103, 2003);
insert into sys_role_menu values (103, 2106);
insert into sys_role_menu values (103, 2107);
insert into sys_role_menu values (103, 2109);
insert into sys_role_menu values (103, 2110);
insert into sys_role_menu values (103, 2004);
insert into sys_role_menu values (103, 2113);
insert into sys_role_menu values (103, 2006);
insert into sys_role_menu values (103, 2007);
insert into sys_role_menu values (103, 2119);
insert into sys_role_menu values (103, 2120);
insert into sys_role_menu values (103, 2121);
insert into sys_role_menu values (103, 2122);
insert into sys_role_menu values (103, 2123);
insert into sys_role_menu values (103, 2124);
insert into sys_role_menu values (103, 2125);
insert into sys_role_menu values (103, 2126);
insert into sys_role_menu values (103, 2127);
insert into sys_role_menu values (103, 2009);
insert into sys_role_menu values (103, 2129);
insert into sys_role_menu values (103, 2130);
insert into sys_role_menu values (103, 2019);
insert into sys_role_menu values (103, 2153);
insert into sys_role_menu values (103, 2156);
insert into sys_role_menu values (103, 2020);
insert into sys_role_menu values (103, 2158);
insert into sys_role_menu values (103, 2159);

-- ------------------------------------------------------------
-- 6. 业务系统参数预置（sys_config 101-135；密钥类配置不入库）
-- ------------------------------------------------------------
insert into sys_config values (101, '000000', '系统名称', 'survey.brand.system-name', '满意度调查系统', 'N', 201, 1, now(), null, null, '系统名称');
insert into sys_config values (102, '000000', '主题色', 'survey.brand.theme-color', '#1759BE', 'N', 201, 1, now(), null, null, '主题色');
insert into sys_config values (103, '000000', '患者端底部说明', 'survey.brand.patient-footer', '感谢您对医院服务的监督与支持', 'N', 201, 1, now(), null, null, '患者端底部说明');
insert into sys_config values (104, '000000', '模板复制策略：QUESTIONS_ONLY / ALL', 'survey.template.copy-options', 'QUESTIONS_ONLY', 'N', 201, 1, now(), null, null, '模板复制策略：QUESTIONS_ONLY / ALL');
insert into sys_config values (105, '000000', '末级审批通过自动生效（false 时人工正式发布）', 'survey.approval.auto-publish', 'true', 'N', 201, 1, now(), null, null, '末级审批通过自动生效（false 时人工正式发布）');
insert into sys_config values (106, '000000', '审批超时 2 倍升级提醒院级管理员', 'survey.approval.overdue-escalate', 'true', 'N', 201, 1, now(), null, null, '审批超时 2 倍升级提醒院级管理员');
insert into sys_config values (107, '000000', '版本未配置最短合理时长时的默认（0=不判定）', 'survey.validity.default-min-duration-seconds', '0', 'N', 201, 1, now(), null, null, '版本未配置最短合理时长时的默认（0=不判定）');
insert into sys_config values (108, '000000', '入口链接默认有效期（小时）', 'survey.link.default-ttl-hours', '168', 'N', 201, 1, now(), null, null, '入口链接默认有效期（小时）');
insert into sys_config values (109, '000000', '回收站保留天数', 'survey.recycle.retention-days', '30', 'N', 201, 1, now(), null, null, '回收站保留天数');
insert into sys_config values (110, '000000', '样本达标计数口径：VALID 有效回收量 / ALL 已回收量', 'survey.delivery.sample-count-policy', 'VALID', 'N', 201, 1, now(), null, null, '样本达标计数口径：VALID 有效回收量 / ALL 已回收量');
insert into sys_config values (111, '000000', '审批通过后未配置投放的首次提醒小时数', 'survey.delivery.pending-remind-hours', '24', 'N', 201, 1, now(), null, null, '审批通过后未配置投放的首次提醒小时数');
insert into sys_config values (112, '000000', '待收集超期升级院级管理员小时数', 'survey.delivery.pending-escalate-hours', '72', 'N', 201, 1, now(), null, null, '待收集超期升级院级管理员小时数');
insert into sys_config values (113, '000000', 'R01 差评答卷低分阈值（5 分制）', 'survey.ticket.trigger.answer-low-score', '2', 'N', 201, 1, now(), null, null, 'R01 差评答卷低分阈值（5 分制）');
insert into sys_config values (114, '000000', 'R02 负向占比阈值', 'survey.ticket.trigger.ai-negative-ratio', '0.3', 'N', 201, 1, now(), null, null, 'R02 负向占比阈值');
insert into sys_config values (115, '000000', 'R02/R03 最小有效样本数', 'survey.ticket.trigger.min-samples', '30', 'N', 201, 1, now(), null, null, 'R02/R03 最小有效样本数');
insert into sys_config values (116, '000000', 'R03 旅程节点满意度阈值', 'survey.ticket.trigger.journey-node-score', '60', 'N', 201, 1, now(), null, null, 'R03 旅程节点满意度阈值');
insert into sys_config values (117, '000000', '合并候选是否自动合并到未闭环工单', 'survey.ticket.auto-merge', 'false', 'N', 201, 1, now(), null, null, '合并候选是否自动合并到未闭环工单');
insert into sys_config values (118, '000000', '同科室同问题合并窗口（天）', 'survey.ticket.merge-window-days', '7', 'N', 201, 1, now(), null, null, '同科室同问题合并窗口（天）');
insert into sys_config values (119, '000000', '单版本逻辑规则数上限', 'survey.logic.max-rules-per-version', '200', 'N', 201, 1, now(), null, null, '单版本逻辑规则数上限');
insert into sys_config values (120, '000000', '防御日志保留天数', 'survey.defense-log.retention-days', '90', 'N', 201, 1, now(), null, null, '防御日志保留天数');
insert into sys_config values (121, '000000', '触达/推送/开放/Webhook 日志保留天数', 'survey.log.retention-days', '180', 'N', 201, 1, now(), null, null, '触达/推送/开放/Webhook 日志保留天数');
insert into sys_config values (122, '000000', 'AI 能力总开关（默认关闭，展示示例结果）', 'survey.ai.enabled', 'false', 'N', 201, 1, now(), null, null, 'AI 能力总开关（默认关闭，展示示例结果）');
insert into sys_config values (123, '000000', '开放接口签名时间窗', 'survey.open.sign-window-seconds', '300', 'N', 201, 1, now(), null, null, '开放接口签名时间窗');
insert into sys_config values (124, '000000', '开放应用默认限流（次/分）', 'survey.open.default-rate-limit-per-min', '100', 'N', 201, 1, now(), null, null, '开放应用默认限流（次/分）');
insert into sys_config values (125, '000000', '导出超过该行数转异步', 'survey.export.async-threshold', '5000', 'N', 201, 1, now(), null, null, '导出超过该行数转异步');
insert into sys_config values (126, '000000', '单次导出最大行数', 'survey.export.max-rows', '50000', 'N', 201, 1, now(), null, null, '单次导出最大行数');
insert into sys_config values (127, '000000', '单次导入最大行数', 'survey.import.max-rows', '10000', 'N', 201, 1, now(), null, null, '单次导入最大行数');
insert into sys_config values (128, '000000', '指标/旅程公式最大长度', 'survey.journey.formula.max-length', '500', 'N', 201, 1, now(), null, null, '指标/旅程公式最大长度');
insert into sys_config values (129, '000000', '分享链接默认有效期（天）', 'survey.bi.default-expire-days', '30', 'N', 201, 1, now(), null, null, '分享链接默认有效期（天）');
insert into sys_config values (130, '000000', 'Webhook 最大重试次数', 'survey.webhook.max-retries', '5', 'N', 201, 1, now(), null, null, 'Webhook 最大重试次数');
insert into sys_config values (131, '000000', '支持语言集合（枚举码，可扩展；本期不内置自动翻译/机翻接口）', 'survey.i18n.supported-langs', '0,1,2,3,4', 'N', 201, 1, now(), null, null, '支持语言集合（SurveyLangEnum 枚举码逗号串:0简中 1繁中 2英 3韩 4日；扩展语言须先追加枚举；本期不内置自动翻译/机翻接口）');
insert into sys_config values (132, '000000', '全局默认语言（枚举码）', 'survey.i18n.default-lang', '0', 'N', 201, 1, now(), null, null, '全局默认语言（SurveyLangEnum 枚举码，默认0简体中文）');
insert into sys_config values (133, '000000', '缺失翻译是否回退默认语言', 'survey.i18n.fallback-enabled', 'true', 'N', 201, 1, now(), null, null, '缺失翻译是否回退默认语言');
insert into sys_config values (134, '000000', '是否启用浏览器语言检测（默认关闭，避免误判）', 'survey.i18n.browser-detect', 'false', 'N', 201, 1, now(), null, null, '是否启用浏览器语言检测（默认关闭，避免误判）');
insert into sys_config values (135, '000000', '详情 texts 内联体积阈值（字节）', 'survey.i18n.texts-inline-max-bytes', '262144', 'N', 201, 1, now(), null, null, '详情接口 texts 内联体积阈值（UTF-8 字节，默认 256KB）；超出降级为 currentLang+defaultLang 并返回 textsPartial=true，前端按需调 GET /app/survey/{id}/texts?lang=（lang 为语言枚举码，如 2）');
insert into sys_config values (136, '000000', '登录方式', 'sys.login.type', 'password', 'Y', 201, 1, now(), null, null, 'password-账号密码登录；captcha-账号密码+图形验证码登录');

-- ------------------------------------------------------------
-- 7. 默认按需建单触发规则（survey_ticket_trigger_rule，R01-R04 / R06；默认仅提示）
--    阈值默认值同时可由 sys_config 覆盖（见第 6 节 survey.ticket.trigger.*）
-- ------------------------------------------------------------
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (1, 'R01', '差评答卷低分触发', 4, '{"lowScore":2,"promptScore":3,"negativeRatio":0.3,"minSamples":30}', 2, 1, 1, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (2, 'R02', 'AI 文本负向主题触发', 3, '{"negativeRatio":0.3,"minSamples":30}', 2, 1, 2, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (3, 'R03', '旅程节点低分触发', 2, '{"nodeScore":60,"minSamples":30}', 2, 1, 1, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (4, 'R04', 'AI 报告整改结论触发', 5, '{"manualConfirm":true}', 2, 1, 1, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (6, 'R06', '系统异常通知（可选）', 7, '{"enabled":false}', 2, 2, 1, 7, 1, null, 1, null, now(), null, null);

-- ------------------------------------------------------------
-- 初始化校验（建议执行后手工核对）
-- ------------------------------------------------------------
-- 框架基础数据：
-- select count(*) from sys_dept where dept_id between 100 and 299;                     -- 期望 59
-- select user_id, user_name, dept_id from sys_user order by user_id;                    -- 仅 admin→201
-- select count(*) from sys_menu where menu_id < 2000;                                   -- 期望 107
-- select count(*) from sys_role where role_id = 1;                                      -- 期望 1
-- select count(*) from sys_role where role_id in (3, 4);                                -- 期望 0（演示角色已清理）
-- select count(*) from sys_dict_type where dict_id < 1000;                              -- 期望 10
-- select count(*) from sys_dict_data where dict_code < 1000;                            -- 期望 34
-- select count(*) from sys_notice;                                                      -- 期望 0（演示公告已清理）
-- select count(*) from sys_oss_config; select count(*) from sys_client;                -- 期望 5 / 2
-- 业务数据：
-- select dict_type, count(*) from sys_dict_type where dict_type like 'survey_%' group by dict_type;
-- select count(*) from sys_menu where menu_id between 2000 and 2999;                    -- 期望 91
-- select count(*) from sys_role where role_key in ('hospital_admin','dept_leader','dept_contact'); -- 期望 3
-- select role_id, count(*) from sys_role_menu where role_id in (101, 102, 103) group by role_id;
--   -- 期望 101=168（框架菜单 77 + 业务菜单按钮 91）、102=49（20 菜单 + 29 按钮）、103=31（10 菜单 + 21 按钮）
-- select config_key, config_value from sys_config where config_key like 'survey.%';
-- select rule_code, action_mode, enabled from survey_ticket_trigger_rule;
-- select count(*) from survey_approval_flow where dept_id is not null;                  -- 期望 59（与 sys_dept 节点数一致）
-- select f.id, f.dept_id, f.dept_name from survey_approval_flow f
--   left join sys_dept d on d.dept_id = f.dept_id
--   where f.dept_id is not null and d.dept_id is null;                                  -- 期望 0
-- select d.dept_id, d.dept_name from sys_dept d
--   left join survey_approval_flow f on f.dept_id = d.dept_id
--   where f.id is null;                                                                 -- 期望 0


-- ------------------------------------------------------------
-- 8. 增量按钮权限（对象中心只读列表权限码）
-- ------------------------------------------------------------
insert into sys_menu values (2169, '联系人查询', 2021, 2, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:contact:list', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2170, '联系人组查询', 2021, 3, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:group:list', '#', 201, 1, now(), null, null, '');
insert into sys_menu values (2171, '自定义字段查询', 2021, 4, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:field:list', '#', 201, 1, now(), null, null, '');
insert into sys_role_menu values (101, 2169);
insert into sys_role_menu values (101, 2170);
insert into sys_role_menu values (101, 2171);
