package org.dromara.survey.operation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.operation.service.dto.PraiseExtractDto;
import org.dromara.survey.operation.service.dto.PraiseStatsDto;
import org.dromara.survey.operation.service.dto.SurveyPraiseDto;

import java.util.List;

/**
 * 表扬（感谢信/锦旗/口头表扬等）服务
 */
public interface ISurveyPraiseService {

    Page<SurveyPraiseDto> page(SurveyPraiseDto query, PageQuery pageQuery);

    SurveyPraiseDto get(Long id);

    Long save(SurveyPraiseDto dto);

    void update(SurveyPraiseDto dto);

    void remove(List<Long> ids);

    PraiseStatsDto stats();

    /** AI 识别预填（关键词/规则抽取，未接模型时返回示例预填） */
    PraiseExtractDto aiExtract(String content);
}
