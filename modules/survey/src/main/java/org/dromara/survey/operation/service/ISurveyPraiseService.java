package org.dromara.survey.operation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.operation.domain.dto.PraiseExtractDto;
import org.dromara.survey.operation.domain.dto.PraiseStatsDto;
import org.dromara.survey.operation.domain.dto.SurveyPraiseDto;

import java.util.List;

/**
 * 表扬（感谢信/锦旗/口头表扬等）服务
 */
public interface ISurveyPraiseService {

    /**
     * 分页查询表扬记录
     */
    Page<SurveyPraiseDto> page(SurveyPraiseDto query, PageQuery pageQuery);

    /**
     * 查询表扬记录详情
     */
    SurveyPraiseDto get(Long id);

    /**
     * 新增表扬记录
     */
    Long save(SurveyPraiseDto dto);

    /**
     * 修改表扬记录
     */
    void update(SurveyPraiseDto dto);

    /**
     * 删除表扬记录
     */
    void remove(List<Long> ids);

    /**
     * 查询表扬统计
     */
    PraiseStatsDto stats();

    /** AI 识别预填（关键词/规则抽取，未接模型时返回示例预填） */
    PraiseExtractDto aiExtract(String content);
}
