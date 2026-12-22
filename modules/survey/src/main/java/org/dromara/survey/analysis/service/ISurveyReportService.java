package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.service.dto.SurveyReportDto;

import java.util.List;
import java.util.Map;

/**
 * AI 智能报告服务
 */
public interface ISurveyReportService {

    Page<SurveyReportDto> page(SurveyReportDto query, PageQuery pageQuery);

    SurveyReportDto get(Long id);

    Long generate(SurveyReportDto dto);

    void updateContent(Long id, String content);

    void remove(List<Long> ids);

    /** 导出（生成打印就绪 HTML，可另存为 PDF） */
    Map<String, Object> export(Long id);
}
