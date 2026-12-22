package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.service.dto.SurveyJourneyDto;

import java.util.List;

/**
 * 患者旅程 服务
 */
public interface ISurveyJourneyService {

    /** 分页 */
    Page<SurveyJourneyDto> page(SurveyJourneyDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyJourneyDto get(Long id);
    /** 新增 */
    Long save(SurveyJourneyDto dto);

    /** 修改 */
    void update(SurveyJourneyDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
