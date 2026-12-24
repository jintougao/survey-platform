package org.dromara.survey.analysis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.analysis.domain.SurveyReport;
import org.dromara.survey.analysis.mapper.SurveyReportMapper;
import org.dromara.survey.analysis.service.ISurveyAnalysisService;
import org.dromara.survey.analysis.service.ISurveyReportService;
import org.dromara.survey.analysis.service.ISurveyStatService;
import org.dromara.survey.analysis.domain.dto.MultiDimOverviewDto;
import org.dromara.survey.analysis.domain.dto.MultiDimQueryDto;
import org.dromara.survey.analysis.domain.dto.SurveyReportDto;
import org.dromara.survey.analysis.domain.dto.SurveyStatDto;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AI 智能报告服务实现（报告内容基于统计结果自动生成模板化摘要；接入大模型后可替换 content 生成）
 */
@Service
public class SurveyReportServiceImpl extends AbstractCrudService<SurveyReportMapper, SurveyReport, SurveyReportDto>
    implements ISurveyReportService {

    private final ISurveyStatService statService;
    private final ISurveyAnalysisService analysisService;

    /**
     * 构造智能报告 CRUD 服务
     */
    public SurveyReportServiceImpl(SurveyReportMapper mapper, ISurveyStatService statService, ISurveyAnalysisService analysisService) {
        super(mapper, SurveyReport.class, SurveyReportDto.class);
        this.statService = statService;
        this.analysisService = analysisService;
    }

    /**
     * 生成智能报告（按范围与期间汇总指标与结论）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generate(SurveyReportDto dto) {
        if (dto == null) {
            throw new ServiceException("报告参数不能为空");
        }
        Date now = new Date();
        SurveyReport entity = new SurveyReport();
        // 报告名称缺省按生成时间自动命名
        entity.setReportName(StringUtils.isBlank(dto.getReportName())
            ? "满意度分析报告-" + new SimpleDateFormat("yyyyMMddHHmm").format(now) : dto.getReportName());
        entity.setAnalysisType(dto.getAnalysisType());
        entity.setScopeType(dto.getScopeType());
        entity.setScopeDeptId(dto.getScopeDeptId());
        entity.setScopeDeptName(dto.getScopeDeptName());
        entity.setSurveyId(dto.getSurveyId());
        entity.setPeriodType(dto.getPeriodType());
        entity.setPeriod(dto.getPeriod());
        // 模板生成报告：初始为未人工编辑状态，模型名标记为模板生成器
        entity.setSampleFlag(1);
        entity.setManualEdited(0);
        entity.setModelName("template-generator");
        entity.setStatus(1);
        entity.setContent(buildContent(dto));
        entity.setFinishedTime(now);
        // 补齐创建人/更新人等审计字段
        Long userId = LoginHelper.getUserId();
        entity.setCreator(userId);
        entity.setUpdater(userId);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        baseMapper.insert(entity);
        return entity.getId();
    }

    /**
     * 手工更新报告内容并标记为已编辑
     */
    @Override
    public void updateContent(Long id, String content) {
        SurveyReport entity = baseMapper.selectById(id);
        if (entity == null) {
            throw new ServiceException("报告不存在");
        }
        entity.setContent(content);
        // 人工编辑后标记 manualEdited=1
        entity.setManualEdited(1);
        entity.setUpdater(LoginHelper.getUserId());
        entity.setUpdateTime(new Date());
        baseMapper.updateById(entity);
    }

    /** 导出（生成打印就绪 HTML，可另存为 PDF） */
    @Override
    public Map<String, Object> export(Long id) {
        SurveyReport entity = baseMapper.selectById(id);
        if (entity == null) {
            throw new ServiceException("报告不存在");
        }
        // 生成打印就绪 HTML：转义特殊字符并将换行转为 <br/>
        String html = "<html><head><meta charset=\"utf-8\"><title>" + safe(entity.getReportName()) + "</title></head><body>"
            + "<h1>" + safe(entity.getReportName()) + "</h1>"
            + "<div>" + safe(entity.getContent()).replace("\n", "<br/>") + "</div>"
            + "</body></html>";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fileName", entity.getReportName() + ".html");
        result.put("contentType", "text/html;charset=UTF-8");
        result.put("html", html);
        return result;
    }

    /**
     * 按报告范围汇总统计与多维分析结果生成正文
     */
    private String buildContent(SurveyReportDto dto) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 报告范围\n");
        sb.append("- 分析类型：").append(dto.getAnalysisType()).append("\n");
        sb.append("- 期间：").append(dto.getPeriod()).append("\n");
        // 报告范围：按全院或指定科室拼接范围信息
        if (dto.getScopeType() != null && dto.getScopeType() == 2) {
            sb.append("- 科室：").append(dto.getScopeDeptName()).append("\n");
        }
        // 分析口径：指定问卷；科室范围(scopeType=2)时限定科室
        MultiDimQueryDto query = new MultiDimQueryDto();
        query.setSurveyId(dto.getSurveyId());
        if (dto.getScopeType() != null && dto.getScopeType() == 2) {
            query.setDeptId(dto.getScopeDeptId());
        }
        sb.append("\n## 核心指标\n");
        // 核心指标取多维分析总览（回收量/有效量/满意度均值）
        MultiDimOverviewDto overview = analysisService.overview(query);
        sb.append("- 回收量：").append(overview.getTotalCount()).append("\n");
        sb.append("- 有效答卷：").append(overview.getValidCount()).append("\n");
        sb.append("- 平均满意度：").append(overview.getAvgSatisfaction()).append("\n");
        // 指定问卷时追加逐题作答统计
        if (dto.getSurveyId() != null) {
            SurveyStatDto stat = statService.stat(dto.getSurveyId(), null);
            sb.append("\n## 题目统计\n");
            stat.getQuestions().forEach(q -> sb.append("- 题目").append(q.getQuestionId())
                .append("（类型").append(q.getQuestionType()).append("）：作答 ").append(q.getAnsweredCount()).append(" 份\n"));
        }
        sb.append("\n> 说明：本报告由系统按统计口径自动摘要生成，供人工复核后使用。\n");
        return sb.toString();
    }

    /**
     * 转义 HTML 特殊字符
     */
    private String safe(String value) {
        return value == null ? "" : value.replace("<", "&lt;").replace(">", "&gt;");
    }
}
