-- ============================================================
-- 满意度调查管理平台 —— 初始化数据（MySQL 8.x）
-- 依据：《满意度问卷系统设计》v1.6 §4.9 / §5.2 / §3.0.4
-- 内容：字典类型/数据、三档角色、菜单与权限码、角色菜单授权、
--       系统参数（sys_config）、默认审批流程、默认按需建单触发规则
-- 脚本分类（共 3 类）：
--   1. 系统表（含初始化数据）：script/sql/ry_vue_5.X.sql、script/sql/ry_job.sql、script/sql/mysql/survey_init_data.sql（本脚本）
--   2. 业务增量表（全量）：script/sql/mysql/survey_schema.sql、script/sql/mysql/survey_schema_ext.sql
--   3. 版本增量表：script/sql/update/（框架）、script/sql/mysql/update/（问卷业务，按版本号有序）
-- 说明：
--   1. 仅用于全新环境一次性初始化（不含幂等去重）；重复执行前请清理对应主键行
--   2. 执行顺序：ry_vue_5.X.sql → ry_job.sql（启用调度时）→ survey_schema.sql → survey_schema_ext.sql → 本脚本；
--      本脚本写入 sys_* 初始化数据，并写入 survey_approval_flow / survey_ticket_trigger_rule 默认行，须在业务建表后执行
--   3. ID 段规划（与 ry_vue_5.X.sql 框架初始化数据无主键/编码交集，不会重复插入）：
--      sys_dict_type 1001+ / sys_dict_data 1001+ / sys_role 101+ /
--      sys_menu 2000+（目录 2000、菜单 2001-2022、按钮 2100+）/ sys_config 101+
--   4. 字典数据中标记"示例"的条目（模板分类/人群/痛点/满意度等级）可按院方口径调整
--   5. 角色菜单为最小可用预置，按钮权限可在 [系统管理-角色管理] 按需勾选
--   6. 密钥类配置（salt / sign-secret / api-key 等）不入库明文，请在部署配置中心设置
-- ============================================================
set names utf8mb4;

-- ------------------------------------------------------------
-- 1. 字典类型与字典数据（sys_dict_type / sys_dict_data）
-- ------------------------------------------------------------
insert into sys_dict_type values (1001, '000000', '满意度问卷类型', 'survey_type', 103, 1, now(), null, null, '问卷类型');
insert into sys_dict_data values (1001, '000000', 0, '门诊', '1', 'survey_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1002, '000000', 1, '住院', '2', 'survey_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1003, '000000', 2, '职工', '3', 'survey_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1004, '000000', 3, '职能部门', '4', 'survey_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1005, '000000', 4, '医技部门', '5', 'survey_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1006, '000000', 5, '其他', '6', 'survey_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1002, '000000', '问卷题型', 'survey_question_type', 103, 1, now(), null, null, '0-10 基线题型（展示映射，后端枚举为准）');
insert into sys_dict_data values (1007, '000000', 0, '单选题', '0', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1008, '000000', 1, '多选题', '1', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1009, '000000', 2, '评分题', '2', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1010, '000000', 3, '长文本题', '3', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1011, '000000', 4, '下拉题', '4', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1012, '000000', 5, '短文本题', '5', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1013, '000000', 6, '多空填空题', '6', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1014, '000000', 7, '矩阵题', '7', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1015, '000000', 8, '级联题', '8', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1016, '000000', 9, '排序题', '9', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1017, '000000', 10, '文件上传题', '10', 'survey_question_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1003, '000000', '模板分类', 'survey_template_category', 103, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1018, '000000', 0, '门诊满意度', '1', 'survey_template_category', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1019, '000000', 1, '住院满意度', '2', 'survey_template_category', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1020, '000000', 2, '职工满意度', '3', 'survey_template_category', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1021, '000000', 3, '医技部门', '4', 'survey_template_category', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1022, '000000', 4, '其他', '5', 'survey_template_category', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1004, '000000', '模板标签', 'survey_template_tag', 103, 1, now(), null, null, '标签由管理端维护（不预置数据）');
insert into sys_dict_type values (1005, '000000', '匿名档', 'survey_anonymity_level', 103, 1, now(), null, null, '1 完全匿名 2 半匿名 3 可追溯实名');
insert into sys_dict_data values (1023, '000000', 0, '完全匿名', '1', 'survey_anonymity_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1024, '000000', 1, '半匿名', '2', 'survey_anonymity_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1025, '000000', 2, '可追溯实名', '3', 'survey_anonymity_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1006, '000000', '回收池', 'survey_answer_pool', 103, 1, now(), null, null, '1 匿名池 2 实名池');
insert into sys_dict_data values (1026, '000000', 0, '匿名池', '1', 'survey_answer_pool', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1027, '000000', 1, '实名池', '2', 'survey_answer_pool', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1007, '000000', '答卷无效原因', 'survey_validity_reason', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1028, '000000', 0, '作答时长过短', 'TOO_FAST', 'survey_validity_reason', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1029, '000000', 1, '必答缺失（导入/兜底）', 'REQUIRED_MISSING', 'survey_validity_reason', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1008, '000000', '逻辑规则类型', 'survey_logic_rule_type', 103, 1, now(), null, null, '优先级：跳题 > 选项关联 > 题目关联');
insert into sys_dict_data values (1030, '000000', 0, '跳题', '1', 'survey_logic_rule_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1031, '000000', 1, '选项关联', '2', 'survey_logic_rule_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1032, '000000', 2, '题目关联', '3', 'survey_logic_rule_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1009, '000000', '回收渠道', 'survey_channel_code', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1033, '000000', 0, '微信公众号', 'WECHAT_MP', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1034, '000000', 1, '短信', 'SMS', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1035, '000000', 2, '企业微信', 'WECOM', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1036, '000000', 3, '支付宝生活号', 'ALIPAY', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1037, '000000', 4, '二维码', 'H5_QR', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1038, '000000', 5, 'H5 链接', 'H5_LINK', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1039, '000000', 6, '网页嵌入', 'EMBED', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1040, '000000', 7, '系统对接', 'SYSTEM_EMBED', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1041, '000000', 8, '办文办会待办', 'OA_TODO', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1042, '000000', 9, '站内消息', 'IN_APP', 'survey_channel_code', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1010, '000000', '投放任务状态', 'survey_delivery_status', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1043, '000000', 0, '草稿', '0', 'survey_delivery_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1044, '000000', 1, '待生效', '1', 'survey_delivery_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1045, '000000', 2, '投放中', '2', 'survey_delivery_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1046, '000000', 3, '已停止', '3', 'survey_delivery_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1047, '000000', 4, '已达标', '4', 'survey_delivery_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1048, '000000', 5, '已结束', '5', 'survey_delivery_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1049, '000000', 6, '已取消', '9', 'survey_delivery_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1011, '000000', '投放周期类型', 'survey_delivery_period_type', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1050, '000000', 0, '长期', '1', 'survey_delivery_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1051, '000000', 1, '一次性', '2', 'survey_delivery_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1052, '000000', 2, '周期', '3', 'survey_delivery_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1012, '000000', '业务触发事件', 'survey_trigger_event', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1053, '000000', 0, '就诊结束', 'VISIT_END', 'survey_trigger_event', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1054, '000000', 1, '出院结算', 'DISCHARGE_SETTLE', 'survey_trigger_event', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1055, '000000', 2, '体检报告出具', 'CHECKUP_REPORT', 'survey_trigger_event', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1056, '000000', 3, '工单闭环', 'TICKET_CLOSED', 'survey_trigger_event', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1057, '000000', 4, '样本达标', 'SAMPLE_REACHED', 'survey_trigger_event', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1058, '000000', 5, '问卷提交', 'SURVEY_SUBMIT', 'survey_trigger_event', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1013, '000000', '工单类型', 'survey_ticket_type', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1059, '000000', 0, '整改工单', '1', 'survey_ticket_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1060, '000000', 1, '通知工单', '2', 'survey_ticket_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1014, '000000', '工单状态', 'survey_ticket_status', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1061, '000000', 0, '初始', '0', 'survey_ticket_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1062, '000000', 1, '整改中', '1', 'survey_ticket_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1063, '000000', 2, '闭环审批中', '2', 'survey_ticket_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1064, '000000', 3, '退回', '3', 'survey_ticket_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1065, '000000', 4, '已闭环', '4', 'survey_ticket_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1066, '000000', 5, '作废', '9', 'survey_ticket_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1015, '000000', '工单来源', 'survey_ticket_source', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1067, '000000', 0, '手工创建', '1', 'survey_ticket_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1068, '000000', 1, '旅程分析', '2', 'survey_ticket_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1069, '000000', 2, 'AI 文本分析', '3', 'survey_ticket_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1070, '000000', 3, '差评答卷', '4', 'survey_ticket_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1071, '000000', 4, 'AI 智能报告', '5', 'survey_ticket_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1072, '000000', 5, '复测未达标（复发工单）', '6', 'survey_ticket_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1073, '000000', 6, '系统通知', '7', 'survey_ticket_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1016, '000000', '表扬类型', 'survey_praise_type', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1074, '000000', 0, '感谢信', '1', 'survey_praise_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1075, '000000', 1, '锦旗', '2', 'survey_praise_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1076, '000000', 2, '退红包', '3', 'survey_praise_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1077, '000000', 3, '口头表扬', '4', 'survey_praise_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1078, '000000', 4, '线上表扬', '5', 'survey_praise_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1017, '000000', '表扬来源', 'survey_praise_source', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1079, '000000', 0, '线上归集', '1', 'survey_praise_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1080, '000000', 1, '线下登记', '2', 'survey_praise_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1018, '000000', '报告分析类型', 'survey_report_analysis_type', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1081, '000000', 0, '患者', '1', 'survey_report_analysis_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1082, '000000', 1, '门诊', '2', 'survey_report_analysis_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1083, '000000', 2, '住院', '3', 'survey_report_analysis_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1084, '000000', 3, '职工', '4', 'survey_report_analysis_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1085, '000000', 4, '职能部门', '5', 'survey_report_analysis_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1086, '000000', 5, '医技部门', '6', 'survey_report_analysis_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1019, '000000', '报告周期类型', 'survey_report_period_type', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1087, '000000', 0, '月报', '1', 'survey_report_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1088, '000000', 1, '季报', '2', 'survey_report_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1089, '000000', 2, '年报', '3', 'survey_report_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1020, '000000', '外部导入来源', 'survey_import_source', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1090, '000000', 0, '国考', '1', 'survey_import_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1091, '000000', 1, '深圳市考', '2', 'survey_import_source', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1021, '000000', '外部导入周期', 'survey_import_period_type', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1092, '000000', 0, '月度', '1', 'survey_import_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1093, '000000', 1, '季度', '2', 'survey_import_period_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1022, '000000', '收集周期', 'survey_collect_cycle', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1094, '000000', 0, '周', '1', 'survey_collect_cycle', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1095, '000000', 1, '月', '2', 'survey_collect_cycle', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1096, '000000', 2, '季', '3', 'survey_collect_cycle', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1097, '000000', 3, '年', '4', 'survey_collect_cycle', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1023, '000000', '人群标签', 'survey_crowd_tag', 103, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1098, '000000', 0, '门诊患者', '1', 'survey_crowd_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1099, '000000', 1, '住院患者', '2', 'survey_crowd_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1100, '000000', 2, '职工', '3', 'survey_crowd_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1024, '000000', '痛点标签', 'survey_pain_tag', 103, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1101, '000000', 0, '候诊时间长', '1', 'survey_pain_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1102, '000000', 1, '服务态度', '2', 'survey_pain_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1103, '000000', 2, '就医环境', '3', 'survey_pain_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1104, '000000', 3, '流程繁琐', '4', 'survey_pain_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1105, '000000', 4, '沟通不足', '5', 'survey_pain_tag', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1025, '000000', '满意度等级', 'survey_satisfaction_level', 103, 1, now(), null, null, '示例值，可按院方口径调整');
insert into sys_dict_data values (1106, '000000', 0, '非常满意', '1', 'survey_satisfaction_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1107, '000000', 1, '满意', '2', 'survey_satisfaction_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1108, '000000', 2, '一般', '3', 'survey_satisfaction_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1109, '000000', 3, '不满意', '4', 'survey_satisfaction_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1110, '000000', 4, '非常不满意', '5', 'survey_satisfaction_level', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1026, '000000', '触发规则启停', 'survey_trigger_rule_status', 103, 1, now(), null, null, '0 停用 1 启用');
insert into sys_dict_data values (1111, '000000', 0, '停用', '0', 'survey_trigger_rule_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1112, '000000', 1, '启用', '1', 'survey_trigger_rule_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1027, '000000', '语言类型', 'survey_lang', 103, 1, now(), null, null, '语言类型枚举SurveyLangEnum（仅追加）;0简体中文 1繁体中文 2英文 3韩文 4日文;BCP-47别名归一化仅用于Accept-Language/Excel导出列，见《题目架构设计》§2.6');
insert into sys_dict_data values (1113, '000000', 0, '简体中文', '0', 'survey_lang', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1114, '000000', 1, '繁體中文', '1', 'survey_lang', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1115, '000000', 2, 'English', '2', 'survey_lang', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1116, '000000', 3, '한국어', '3', 'survey_lang', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1117, '000000', 4, '日本語', '4', 'survey_lang', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1028, '000000', '翻译文本归属', 'survey_text_biz_type', 103, 1, now(), null, null, 'survey_text.biz_type存1/2/6/7/8;3/4/5题目题干/标题/选项为接口层统一视图（数据源survey_question_text）');
insert into sys_dict_data values (1118, '000000', 0, '问卷标题', '1', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1119, '000000', 1, '问卷说明', '2', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1120, '000000', 2, '题目题干', '3', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '接口层视图:数据来自survey_question_text(field=question_text)');
insert into sys_dict_data values (1121, '000000', 3, '题目标题', '4', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '接口层视图:数据来自survey_question_text(field=question_title)');
insert into sys_dict_data values (1122, '000000', 4, '选项 label', '5', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '接口层视图:数据来自survey_question_text(field=label)');
insert into sys_dict_data values (1123, '000000', 5, '提示语', '6', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '版本级reminder_text;接口层另合成survey_question_text的fill_hint/schema_label');
insert into sys_dict_data values (1124, '000000', 6, '按钮/界面文案', '7', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1125, '000000', 7, '结束页文案', '8', 'survey_text_biz_type', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1029, '000000', '翻译文本状态', 'survey_text_translate_status', 103, 1, now(), null, null, 'survey_text/survey_question_text.translate_status;仅2人工确认且text非空有效下发');
insert into sys_dict_data values (1126, '000000', 0, '待翻译', '0', 'survey_text_translate_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1127, '000000', 1, '机器初稿', '1', 'survey_text_translate_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1128, '000000', 2, '人工确认', '2', 'survey_text_translate_status', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_type values (1030, '000000', '题目译文字段', 'survey_question_text_field', 103, 1, now(), null, null, 'survey_question_text.field（题目库级多语言译文）');
insert into sys_dict_data values (1129, '000000', 0, '题目标题', 'question_title', 'survey_question_text_field', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1130, '000000', 1, '题目题干', 'question_text', 'survey_question_text_field', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1131, '000000', 2, '填写提示', 'fill_hint', 'survey_question_text_field', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1132, '000000', 3, '选项文案', 'label', 'survey_question_text_field', '', 'default', 'N', 103, 1, now(), null, null, '');
insert into sys_dict_data values (1133, '000000', 4, '题型契约文案', 'schema_label', 'survey_question_text_field', '', 'default', 'N', 103, 1, now(), null, null, '评分labels/多空subKey/矩阵行列标签等options_schema内文案');

-- ------------------------------------------------------------
-- 2. 三档角色预置（sys_role；不新增第四档）
-- ------------------------------------------------------------
insert into sys_role values (101, '000000', '院级管理员', 'hospital_admin', 10, '1', 1, 1, '0', '0', 103, 1, now(), null, null, '满意度平台-院级管理员（全院数据+系统设置）');
insert into sys_role values (102, '000000', '科室领导',   'dept_leader',   11, '4', 1, 1, '0', '0', 103, 1, now(), null, null, '满意度平台-科室领导（本部门及以下）');
insert into sys_role values (103, '000000', '科室接口人', 'dept_contact',  12, '5', 1, 1, '0', '0', 103, 1, now(), null, null, '满意度平台-科室接口人（本人创建+本科室业务）');

-- ------------------------------------------------------------
-- 3. 菜单与权限码（sys_menu，对应 §5.2 全部权限码）
--    目录 2000；菜单 2001-2022；按钮 2100+
-- ------------------------------------------------------------
insert into sys_menu values (2000, '满意度调查', 0, 5, 'survey', null, '', 1, 0, 'M', '0', '0', null, 'star', 103, 1, now(), null, null, '');
insert into sys_menu values (2001, '工作台', 2000, 1, 'workbench', 'survey/workbench/index', '', 1, 0, 'C', '0', '0', 'survey:workbench:view', 'dashboard', 103, 1, now(), null, null, '');
insert into sys_menu values (2002, '问卷模板', 2000, 2, 'template', 'survey/template/index', '', 1, 0, 'C', '0', '0', 'survey:template:list', 'documentation', 103, 1, now(), null, null, '');
insert into sys_menu values (2101, '新增模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2102, '修改模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2103, '删除模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2104, '启停模板', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:enable', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2105, '引用模板生成问卷', 2002, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:template:use', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2003, '问卷管理', 2000, 3, 'manage', 'survey/manage/index', '', 1, 0, 'C', '0', '0', 'survey:manage:list', 'form', 103, 1, now(), null, null, '');
insert into sys_menu values (2106, '新增问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2107, '编辑问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2108, '删除问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2109, '新建版本', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:version', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2110, '下线问卷', 2003, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:manage:offline', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2004, '审批中心', 2000, 4, 'approval', 'survey/approval/index', '', 1, 0, 'C', '0', '0', 'survey:approval:list', 'checkbox', 103, 1, now(), null, null, '');
insert into sys_menu values (2111, '审批通过', 2004, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval:approve', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2112, '审批驳回', 2004, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval:reject', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2113, '撤回审批', 2004, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval:cancel', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2005, '审批流程设置', 2000, 5, 'approval-flow', 'survey/approval-flow/index', '', 1, 0, 'C', '0', '0', 'survey:approval-flow:list', 'tree', 103, 1, now(), null, null, '');
insert into sys_menu values (2114, '新增审批流程', 2005, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval-flow:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2115, '编辑审批流程', 2005, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval-flow:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2116, '删除审批流程', 2005, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:approval-flow:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2006, '问卷回收站', 2000, 6, 'recycle', 'survey/recycle/index', '', 1, 0, 'C', '0', '0', 'survey:recycle:list', 'delete', 103, 1, now(), null, null, '');
insert into sys_menu values (2117, '恢复问卷', 2006, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:recycle:restore', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2118, '彻底删除', 2006, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:recycle:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2007, '投放管理', 2000, 7, 'delivery', 'survey/delivery/index', '', 1, 0, 'C', '0', '0', 'survey:delivery:list', 'guide', 103, 1, now(), null, null, '');
insert into sys_menu values (2119, '新增投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2120, '编辑投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2121, '取消投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2122, '开始投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:start', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2123, '停止投放', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:stop', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2124, '手动下发', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:trigger', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2125, '生成链接/二维码', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:link', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2126, '短信下发', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:sms', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2127, '待办下发', 2007, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:delivery:todo', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2008, '渠道承载', 2000, 8, 'channel', 'survey/channel/index', '', 1, 0, 'C', '0', '0', 'survey:channel:list', 'link', 103, 1, now(), null, null, '');
insert into sys_menu values (2128, '配置渠道承载', 2008, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:channel:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2009, '答卷回收', 2000, 9, 'answer', 'survey/answer/index', '', 1, 0, 'C', '0', '0', 'survey:answer:list', 'list', 103, 1, now(), null, null, '');
insert into sys_menu values (2129, '查看答卷详情', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:detail', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2130, '导出答卷', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:export', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2131, '标记已处理', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2132, '查看原始业务ID', 2009, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:answer:raw', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2010, '统计分析', 2000, 10, 'stat', 'survey/stat/index', '', 1, 0, 'C', '0', '0', 'survey:stat:view', 'chart', 103, 1, now(), null, null, '');
insert into sys_menu values (2011, '多维分析', 2000, 11, 'analysis', 'survey/analysis/index', '', 1, 0, 'C', '0', '0', 'survey:analysis:view', 'chart', 103, 1, now(), null, null, '');
insert into sys_menu values (2012, 'AI 文本分析', 2000, 12, 'analysis-text', 'survey/analysis-text/index', '', 1, 0, 'C', '0', '0', 'survey:analysis:text', 'documentation', 103, 1, now(), null, null, '');
insert into sys_menu values (2133, '重新分析', 2012, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:analysis:text:reanalyze', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2013, '指标管理', 2000, 13, 'metric', 'survey/metric/index', '', 1, 0, 'C', '0', '0', 'survey:metric:list', 'edit', 103, 1, now(), null, null, '');
insert into sys_menu values (2134, '新增指标', 2013, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:metric:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2135, '编辑指标', 2013, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:metric:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2136, '删除指标', 2013, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:metric:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2014, 'BI 自定义报表', 2000, 14, 'bi', 'survey/bi/index', '', 1, 0, 'C', '0', '0', 'survey:bi:list', 'chart', 103, 1, now(), null, null, '');
insert into sys_menu values (2137, '新增看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2138, '编辑看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2139, '删除看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2140, '分享看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:share', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2141, '推送看板', 2014, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:bi:push', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2015, '旅程分析', 2000, 15, 'journey', 'survey/journey/index', '', 1, 0, 'C', '0', '0', 'survey:journey:list', 'nested', 103, 1, now(), null, null, '');
insert into sys_menu values (2142, '新增旅程', 2015, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:journey:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2143, '编辑旅程', 2015, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:journey:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2144, '删除旅程', 2015, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:journey:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2016, '数据导入', 2000, 16, 'import', 'survey/import/index', '', 1, 0, 'C', '0', '0', 'survey:import:list', 'upload', 103, 1, now(), null, null, '');
insert into sys_menu values (2145, '导入数据', 2016, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:import:import', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2146, '删除批次', 2016, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:import:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2017, '运营驾驶舱', 2000, 17, 'cockpit', 'survey/cockpit/index', '', 1, 0, 'C', '0', '0', 'survey:cockpit:view', 'monitor', 103, 1, now(), null, null, '');
insert into sys_menu values (2147, '科室驾驶舱', 2017, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:cockpit:dept', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2018, 'AI 智能报告', 2000, 18, 'report', 'survey/report/index', '', 1, 0, 'C', '0', '0', 'survey:report:list', 'documentation', 103, 1, now(), null, null, '');
insert into sys_menu values (2148, '生成报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:generate', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2149, '修正报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2150, '删除报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2151, '导出报告', 2018, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:report:export', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2019, '工单管理', 2000, 19, 'ticket', 'survey/ticket/index', '', 1, 0, 'C', '0', '0', 'survey:ticket:list', 'clipboard', 103, 1, now(), null, null, '');
insert into sys_menu values (2152, '手工建单', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2153, '编辑工单', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2154, '闭环审批通过', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:approve', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2155, '闭环审批驳回', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:reject', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2156, '已阅办结', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:read', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2157, '触发规则维护', 2019, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:ticket:rule', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2020, '表扬管理', 2000, 20, 'praise', 'survey/praise/index', '', 1, 0, 'C', '0', '0', 'survey:praise:list', 'star', 103, 1, now(), null, null, '');
insert into sys_menu values (2158, '表扬统计', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:stats', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2159, '录入表扬', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:add', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2160, '编辑表扬', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2161, '删除表扬', 2020, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:praise:remove', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2021, '调研对象中心', 2000, 21, 'object', 'survey/object/index', '', 1, 0, 'C', '0', '0', 'survey:object:patient:list', 'peoples', 103, 1, now(), null, null, '');
insert into sys_menu values (2162, '联系人维护', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:contact:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2163, '联系人组维护', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:group:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2164, '自定义字段维护', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:field:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2165, '员工档案', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:employee:list', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2166, '员工导入', 2021, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:object:employee:import', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2022, '集成与开放', 2000, 22, 'integration', 'survey/integration/index', '', 1, 0, 'C', '0', '0', 'survey:integration:list', 'tool', 103, 1, now(), null, null, '');
insert into sys_menu values (2167, '编辑集成配置', 2022, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:integration:edit', '#', 103, 1, now(), null, null, '');
insert into sys_menu values (2168, '测试/模拟', 2022, 1, '', '', '', 1, 0, 'F', '0', '0', 'survey:integration:test', '#', 103, 1, now(), null, null, '');

-- ------------------------------------------------------------
-- 4. 角色-菜单授权（sys_role_menu；最小可用预置，可在角色管理调整）
--    hospital_admin：全部；dept_leader / dept_contact：仅目录+菜单，不含按钮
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
insert into sys_role_menu values (102, 2000);
insert into sys_role_menu values (102, 2001);
insert into sys_role_menu values (102, 2002);
insert into sys_role_menu values (102, 2003);
insert into sys_role_menu values (102, 2004);
insert into sys_role_menu values (102, 2006);
insert into sys_role_menu values (102, 2009);
insert into sys_role_menu values (102, 2010);
insert into sys_role_menu values (102, 2011);
insert into sys_role_menu values (102, 2012);
insert into sys_role_menu values (102, 2013);
insert into sys_role_menu values (102, 2014);
insert into sys_role_menu values (102, 2015);
insert into sys_role_menu values (102, 2016);
insert into sys_role_menu values (102, 2017);
insert into sys_role_menu values (102, 2018);
insert into sys_role_menu values (102, 2019);
insert into sys_role_menu values (102, 2020);
insert into sys_role_menu values (102, 2021);
insert into sys_role_menu values (103, 2000);
insert into sys_role_menu values (103, 2001);
insert into sys_role_menu values (103, 2003);
insert into sys_role_menu values (103, 2006);
insert into sys_role_menu values (103, 2009);
insert into sys_role_menu values (103, 2019);

-- ------------------------------------------------------------
-- 5. 系统参数预置（sys_config；密钥类配置不入库）
-- ------------------------------------------------------------
insert into sys_config values (101, '000000', '系统名称（品牌）', 'survey.brand.system-name', '满意度调查系统', 'N', 103, 1, now(), null, null, '系统名称（品牌）');
insert into sys_config values (102, '000000', '主题色（品牌）', 'survey.brand.theme-color', '#1759BE', 'N', 103, 1, now(), null, null, '主题色（品牌）');
insert into sys_config values (103, '000000', '患者端底部说明（品牌）', 'survey.brand.patient-footer', '感谢您对医院服务的监督与支持', 'N', 103, 1, now(), null, null, '患者端底部说明（品牌）');
insert into sys_config values (104, '000000', '模板复制策略：QUESTIONS_ONLY / ALL', 'survey.template.copy-options', 'QUESTIONS_ONLY', 'N', 103, 1, now(), null, null, '模板复制策略：QUESTIONS_ONLY / ALL');
insert into sys_config values (105, '000000', '末级审批通过自动生效（false 时人工正式发布）', 'survey.approval.auto-publish', 'true', 'N', 103, 1, now(), null, null, '末级审批通过自动生效（false 时人工正式发布）');
insert into sys_config values (106, '000000', '审批超时 2 倍升级提醒院级管理员', 'survey.approval.overdue-escalate', 'true', 'N', 103, 1, now(), null, null, '审批超时 2 倍升级提醒院级管理员');
insert into sys_config values (107, '000000', '版本未配置最短合理时长时的默认（0=不判定）', 'survey.validity.default-min-duration-seconds', '0', 'N', 103, 1, now(), null, null, '版本未配置最短合理时长时的默认（0=不判定）');
insert into sys_config values (108, '000000', '入口链接默认有效期（小时）', 'survey.link.default-ttl-hours', '168', 'N', 103, 1, now(), null, null, '入口链接默认有效期（小时）');
insert into sys_config values (109, '000000', '回收站保留天数', 'survey.recycle.retention-days', '30', 'N', 103, 1, now(), null, null, '回收站保留天数');
insert into sys_config values (110, '000000', '样本达标计数口径：VALID 有效回收量 / ALL 已回收量', 'survey.delivery.sample-count-policy', 'VALID', 'N', 103, 1, now(), null, null, '样本达标计数口径：VALID 有效回收量 / ALL 已回收量');
insert into sys_config values (111, '000000', '审批通过后未配置投放的首次提醒小时数', 'survey.delivery.pending-remind-hours', '24', 'N', 103, 1, now(), null, null, '审批通过后未配置投放的首次提醒小时数');
insert into sys_config values (112, '000000', '待收集超期升级院级管理员小时数', 'survey.delivery.pending-escalate-hours', '72', 'N', 103, 1, now(), null, null, '待收集超期升级院级管理员小时数');
insert into sys_config values (113, '000000', 'R01 差评答卷低分阈值（5 分制）', 'survey.ticket.trigger.answer-low-score', '2', 'N', 103, 1, now(), null, null, 'R01 差评答卷低分阈值（5 分制）');
insert into sys_config values (114, '000000', 'R02 负向占比阈值', 'survey.ticket.trigger.ai-negative-ratio', '0.3', 'N', 103, 1, now(), null, null, 'R02 负向占比阈值');
insert into sys_config values (115, '000000', 'R02/R03 最小有效样本数', 'survey.ticket.trigger.min-samples', '30', 'N', 103, 1, now(), null, null, 'R02/R03 最小有效样本数');
insert into sys_config values (116, '000000', 'R03 旅程节点满意度阈值', 'survey.ticket.trigger.journey-node-score', '60', 'N', 103, 1, now(), null, null, 'R03 旅程节点满意度阈值');
insert into sys_config values (117, '000000', '合并候选是否自动合并到未闭环工单', 'survey.ticket.auto-merge', 'false', 'N', 103, 1, now(), null, null, '合并候选是否自动合并到未闭环工单');
insert into sys_config values (118, '000000', '同科室同问题合并窗口（天）', 'survey.ticket.merge-window-days', '7', 'N', 103, 1, now(), null, null, '同科室同问题合并窗口（天）');
insert into sys_config values (119, '000000', '单版本逻辑规则数上限', 'survey.logic.max-rules-per-version', '200', 'N', 103, 1, now(), null, null, '单版本逻辑规则数上限');
insert into sys_config values (120, '000000', '防御日志保留天数', 'survey.defense-log.retention-days', '90', 'N', 103, 1, now(), null, null, '防御日志保留天数');
insert into sys_config values (121, '000000', '触达/推送/开放/Webhook 日志保留天数', 'survey.log.retention-days', '180', 'N', 103, 1, now(), null, null, '触达/推送/开放/Webhook 日志保留天数');
insert into sys_config values (122, '000000', 'AI 能力总开关（默认关闭，展示示例结果）', 'survey.ai.enabled', 'false', 'N', 103, 1, now(), null, null, 'AI 能力总开关（默认关闭，展示示例结果）');
insert into sys_config values (123, '000000', '开放接口签名时间窗', 'survey.open.sign-window-seconds', '300', 'N', 103, 1, now(), null, null, '开放接口签名时间窗');
insert into sys_config values (124, '000000', '开放应用默认限流（次/分）', 'survey.open.default-rate-limit-per-min', '100', 'N', 103, 1, now(), null, null, '开放应用默认限流（次/分）');
insert into sys_config values (125, '000000', '导出超过该行数转异步', 'survey.export.async-threshold', '5000', 'N', 103, 1, now(), null, null, '导出超过该行数转异步');
insert into sys_config values (126, '000000', '单次导出最大行数', 'survey.export.max-rows', '50000', 'N', 103, 1, now(), null, null, '单次导出最大行数');
insert into sys_config values (127, '000000', '单次导入最大行数', 'survey.import.max-rows', '10000', 'N', 103, 1, now(), null, null, '单次导入最大行数');
insert into sys_config values (128, '000000', '指标/旅程公式最大长度', 'survey.journey.formula.max-length', '500', 'N', 103, 1, now(), null, null, '指标/旅程公式最大长度');
insert into sys_config values (129, '000000', '分享链接默认有效期（天）', 'survey.bi.default-expire-days', '30', 'N', 103, 1, now(), null, null, '分享链接默认有效期（天）');
insert into sys_config values (130, '000000', 'Webhook 最大重试次数', 'survey.webhook.max-retries', '5', 'N', 103, 1, now(), null, null, 'Webhook 最大重试次数');
insert into sys_config values (131, '000000', '支持语言集合（枚举码，可扩展；本期不内置自动翻译/机翻接口）', 'survey.i18n.supported-langs', '0,1,2,3,4', 'N', 103, 1, now(), null, null, '支持语言集合（SurveyLangEnum 枚举码逗号串:0简中 1繁中 2英 3韩 4日；扩展语言须先追加枚举；本期不内置自动翻译/机翻接口）');
insert into sys_config values (132, '000000', '全局默认语言（枚举码）', 'survey.i18n.default-lang', '0', 'N', 103, 1, now(), null, null, '全局默认语言（SurveyLangEnum 枚举码，默认0简体中文）');
insert into sys_config values (133, '000000', '缺失翻译是否回退默认语言', 'survey.i18n.fallback-enabled', 'true', 'N', 103, 1, now(), null, null, '缺失翻译是否回退默认语言');
insert into sys_config values (134, '000000', '是否启用浏览器语言检测（默认关闭，避免误判）', 'survey.i18n.browser-detect', 'false', 'N', 103, 1, now(), null, null, '是否启用浏览器语言检测（默认关闭，避免误判）');
insert into sys_config values (135, '000000', '详情 texts 内联体积阈值（字节）', 'survey.i18n.texts-inline-max-bytes', '262144', 'N', 103, 1, now(), null, null, '详情接口 texts 内联体积阈值（UTF-8 字节，默认 256KB）；超出降级为 currentLang+defaultLang 并返回 textsPartial=true，前端按需调 GET /app/survey/{id}/texts?lang=（lang 为语言枚举码，如 2）');

-- ------------------------------------------------------------
-- 6. 默认审批流程（survey_approval_flow 全局默认行：dept_id 为空）
--    一级=角色 dept_leader，二级=角色 hospital_admin，时限 24h，超时提醒开启
-- ------------------------------------------------------------
insert into survey_approval_flow (id, dept_id, dept_name, level1_approver_type, level1_approver_value, level2_approver_type, level2_approver_value, timeout_hours, remind_flag, status, creator, create_time, updater, update_time) values (1, null, null, 1, 'dept_leader', 1, 'hospital_admin', 24, 1, 0, null, now(), null, null);

-- ------------------------------------------------------------
-- 7. 默认按需建单触发规则（survey_ticket_trigger_rule，R01-R04 / R06；默认仅提示）
--    阈值默认值同时可由 sys_config 覆盖（见第 5 节 survey.ticket.trigger.*）
-- ------------------------------------------------------------
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (1, 'R01', '差评答卷低分触发', 4, '{"lowScore":2,"promptScore":3,"negativeRatio":0.3,"minSamples":30}', 2, 1, 1, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (2, 'R02', 'AI 文本负向主题触发', 3, '{"negativeRatio":0.3,"minSamples":30}', 2, 1, 2, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (3, 'R03', '旅程节点低分触发', 2, '{"nodeScore":60,"minSamples":30}', 2, 1, 1, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (4, 'R04', 'AI 报告整改结论触发', 5, '{"manualConfirm":true}', 2, 1, 1, 7, 2, null, 1, null, now(), null, null);
insert into survey_ticket_trigger_rule (id, rule_code, rule_name, trigger_source, condition_json, action_mode, ticket_type, priority, due_days, resp_dept_strategy, resp_dept_id, enabled, creator, create_time, updater, update_time) values (6, 'R06', '系统异常通知（可选）', 7, '{"enabled":false}', 2, 2, 1, 7, 1, null, 1, null, now(), null, null);

-- ------------------------------------------------------------
-- 初始化校验（建议执行后手工核对）
-- ------------------------------------------------------------
-- select dict_type, count(*) from sys_dict_type where dict_type like 'survey_%' group by dict_type;
-- select count(*) from sys_menu where menu_id between 2000 and 2999;
-- select count(*) from sys_role where role_key in ('hospital_admin','dept_leader','dept_contact');
-- select config_key, config_value from sys_config where config_key like 'survey.%';
-- select rule_code, action_mode, enabled from survey_ticket_trigger_rule;
-- select id, dept_id, status from survey_approval_flow;

