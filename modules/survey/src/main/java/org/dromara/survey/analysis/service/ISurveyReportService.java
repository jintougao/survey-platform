package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.domain.dto.SurveyReportDto;

import java.util.List;
import java.util.Map;

/**
 * AI 智能报告服务
 */
public interface ISurveyReportService {

    /**
     * 分页查询智能报告
     */
    Page<SurveyReportDto> page(SurveyReportDto query, PageQuery pageQuery);

    /**
     * 查询智能报告详情
     */
    SurveyReportDto get(Long id);

    /**
     * 生成智能报告
     */
    Long generate(SurveyReportDto dto);

    /**
     * 手工更新报告内容
     */
    void updateContent(Long id, String content);

    /**
     * 删除智能报告
     */
    void remove(List<Long> ids);

    /** 导出（生成打印就绪 HTML，可另存为 PDF） */
    Map<String, Object> export(Long id);
}
