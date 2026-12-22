package org.dromara.survey.workbench.service;

import java.util.List;
import java.util.Map;

/**
 * 工作台服务（只读聚合）
 */
public interface IWorkbenchService {

    Map<String, Object> overview();

    List<Map<String, Object>> recentSurveys();

    Map<String, Object> todos();
}
