package org.dromara.survey.analysis.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.support.crud.VoConverter;
import org.dromara.survey.analysis.domain.vo.SurveyPushTaskVo;
import org.dromara.survey.analysis.service.ISurveyPushTaskService;
import org.dromara.survey.analysis.domain.dto.SurveyPushTaskDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.dromara.common.idempotent.annotation.RepeatSubmit;
import java.util.List;

/**
 * BI 定时推送任务
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/bi/push-task")
public class SurveyPushTaskController extends BaseController {

    private final ISurveyPushTaskService surveyPushTaskService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:bi:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyPushTaskVo> page(SurveyPushTaskVo reqVo, PageQuery pageQuery) {
        Page<SurveyPushTaskDto> page = surveyPushTaskService.page(VoConverter.toDto(reqVo, SurveyPushTaskDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyPushTaskVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:bi:list")
    @GetMapping("/{id}")
    public R<SurveyPushTaskVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyPushTaskService.get(id), SurveyPushTaskVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:bi:push")
    @Log(title = "BI 定时推送任务", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyPushTaskVo reqVo) {
        return R.ok(surveyPushTaskService.save(VoConverter.toDto(reqVo, SurveyPushTaskDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:bi:push")
    @Log(title = "BI 定时推送任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyPushTaskVo reqVo) {
        surveyPushTaskService.update(VoConverter.toDto(reqVo, SurveyPushTaskDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:bi:push")
    @Log(title = "BI 定时推送任务", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyPushTaskService.remove(ids);
        return R.ok();
    }
}
