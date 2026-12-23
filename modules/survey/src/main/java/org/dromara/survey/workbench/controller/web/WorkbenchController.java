package org.dromara.survey.workbench.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.workbench.service.IWorkbenchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 工作台
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/workbench")
public class WorkbenchController extends BaseController {

    private final IWorkbenchService workbenchService;

    /**
     * 查询工作台概览
     */
    @SaCheckPermission("survey:workbench:view")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(workbenchService.overview());
    }

    /**
     * 查询最近更新的问卷
     */
    @SaCheckPermission("survey:workbench:view")
    @GetMapping("/recent-surveys")
    public R<List<Map<String, Object>>> recentSurveys() {
        return R.ok(workbenchService.recentSurveys());
    }

    /**
     * 查询待办汇总
     */
    @SaCheckPermission("survey:workbench:view")
    @GetMapping("/todos")
    public R<Map<String, Object>> todos() {
        return R.ok(workbenchService.todos());
    }
}
