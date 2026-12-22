/**
 * 满意度问卷业务模块（Maven 模块 {@code modules/survey}，域优先包结构）
 *
 * <p>包结构见《满意度问卷系统设计》§2.5.2，域间依赖规则：</p>
 * <ul>
 *     <li>{@code survey}：问卷域（模板/版本/审批/题目关系/逻辑规则/多语言/回收站）</li>
 *     <li>{@code collect}：采集域（投放/作答回收/对象中心）</li>
 *     <li>{@code analysis}：分析域（指标/统计/交叉分析/AI 报告/驾驶舱/BI/旅程/导入）</li>
 *     <li>{@code operation}：运营域（工单/表扬）</li>
 *     <li>{@code integration}：集成与开放（开放平台验签/事件规则/Webhook/渠道与外部适配器）</li>
 *     <li>{@code workbench}：工作台（只读聚合，不拥有表）</li>
 *     <li>{@code support}：跨域基础设施（业务实体基类、事件、配置、文件等）</li>
 * </ul>
 *
 * <p><b>域内分层约定（新结构规范）</b>：</p>
 * <pre>
 * {domain}
 * ├── controller/{web,app,open}     Web 层：只收发 VO（XxxReqVo / XxxVo），Web 封装（TableDataInfo / R）只在此层
 * ├── controller/.../vo             VO：前端出参 / 入参，仅 Controller 与 Converter 使用
 * ├── converter                      对象转换（MapStruct Plus）：ReqVo → DTO、DTO → Vo，集中处理枚举文案等补充逻辑
 * ├── service                        ISurveyXxxService：入参出参统一为 DTO（XxxDto / XxxQueryDto），不出现 VO / TableDataInfo
 * ├── service/impl                   Service 实现，依赖 MapStruct 转换的 Mapper 直接产出 DTO
 * ├── service/dto                    DTO：服务层传输对象（@AutoMapper 指向实体）
 * ├── mapper                         BaseMapperPlus&lt;Entity, XxxDto&gt;，第二个泛型为 DTO
 * ├── domain                         实体 / 枚举（与 DDL 一一对应）
 * ├── event                          本域事件（跨域事件放 support.event）
 * └── support                        域内辅助类
 * </pre>
 *
 * <p>说明：系统模块 {@code modules/system} 保持 RuoYi 原生 Bo/Vo 写法，本模块不混用该风格；
 * 跨模块调用时在边界转 DTO，不把 Bo/Vo 传入本模块。</p>
 */
package org.dromara.survey;
