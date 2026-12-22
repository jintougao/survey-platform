package org.dromara.survey.engine.param;

import java.util.Map;

/**
 * 外部参数上下文（供规则求值与文案占位符渲染使用）
 * <p>见《问卷题目架构设计》§5.11；来源为网关身份头（本期）或参数服务（二期）。</p>
 *
 * @param userType 用户类型（缺省 PUBLIC）
 * @param deptId   科室ID
 * @param deptName 科室名称
 * @param postId   岗位ID
 * @param postName 岗位名称
 * @param extra    扩展参数
 */
public record ParamContext(String userType, Long deptId, String deptName,
                           Long postId, String postName, Map<String, String> extra) {
}
