package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.service.dto.SurveyPushTaskDto;

import java.util.List;

/**
 * BI 定时推送任务 服务
 */
public interface ISurveyPushTaskService {

    /** 分页 */
    Page<SurveyPushTaskDto> page(SurveyPushTaskDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyPushTaskDto get(Long id);
    /** 新增 */
    Long save(SurveyPushTaskDto dto);

    /** 修改 */
    void update(SurveyPushTaskDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
