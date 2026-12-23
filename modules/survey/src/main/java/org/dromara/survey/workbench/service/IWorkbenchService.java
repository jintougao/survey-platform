package org.dromara.survey.workbench.service;

import java.util.List;
import java.util.Map;

/**
 * 工作台服务（只读聚合）
 */
public interface IWorkbenchService {

    /**
     * 查询工作台概览统计
     */
    Map<String, Object> overview();

    /**
     * 查询最近更新的问卷
     */
    List<Map<String, Object>> recentSurveys();

    /**
     * 查询待办汇总
     */
    Map<String, Object> todos();
}
