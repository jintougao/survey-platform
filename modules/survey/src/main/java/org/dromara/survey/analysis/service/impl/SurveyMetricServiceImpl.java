package org.dromara.survey.analysis.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.analysis.domain.SurveyMetric;
import org.dromara.survey.analysis.mapper.SurveyMetricMapper;
import org.dromara.survey.analysis.service.ISurveyMetricService;
import org.dromara.survey.analysis.domain.dto.SurveyMetricDto;
import org.dromara.survey.collect.domain.SurveyAnswer;
import org.dromara.survey.collect.mapper.SurveyAnswerMapper;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 指标口径服务实现
 */
@Service
public class SurveyMetricServiceImpl extends AbstractCrudService<SurveyMetricMapper, SurveyMetric, SurveyMetricDto>
    implements ISurveyMetricService {

    private final SurveyAnswerMapper answerMapper;

    /**
     * 构造指标口径 CRUD 服务
     */
    public SurveyMetricServiceImpl(SurveyMetricMapper mapper, SurveyAnswerMapper answerMapper) {
        super(mapper, SurveyMetric.class, SurveyMetricDto.class);
        this.answerMapper = answerMapper;
    }

    /**
     * 新增指标口径（校验编码唯一性）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(SurveyMetricDto dto) {
        validate(dto);
        return super.save(dto);
    }

    /**
     * 修改指标口径
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SurveyMetricDto dto) {
        validate(dto);
        super.update(dto);
    }

    /** 按口径即时重算当前值 */
    @Override
    public Map<String, Object> recalc(Long id) {
        SurveyMetric metric = baseMapper.selectById(id);
        if (metric == null) {
            throw new ServiceException("指标口径不存在");
        }
        // 解析配置的问卷ID列表（兼容 JSON 数组字符串，忽略非法值）
        List<Long> surveyIds = new ArrayList<>();
        if (StringUtils.isNotBlank(metric.getSurveyIds())) {
            String raw = metric.getSurveyIds().replace("[", "").replace("]", "").replace("\"", "");
            for (String part : raw.split(",")) {
                if (StringUtils.isNotBlank(part)) {
                    try {
                        surveyIds.add(Long.valueOf(part.trim()));
                    } catch (NumberFormatException ignored) {
                        // 忽略非法问卷ID
                    }
                }
            }
        }
        // 仅统计未删除且已提交的答卷
        List<SurveyAnswer> answers = answerMapper.selectList(Wrappers.<SurveyAnswer>lambdaQuery()
            .in(!surveyIds.isEmpty(), SurveyAnswer::getSurveyId, surveyIds)
            .eq(SurveyAnswer::getEnable, 0)
            .eq(SurveyAnswer::getStatus, 1));
        long valid = answers.stream().filter(a -> Integer.valueOf(1).equals(a.getValidFlag())).count();
        // 指标类型：1 满意度均值（默认）/ 2 回收量 / 3 有效率
        int type = metric.getMetricType() == null ? 1 : metric.getMetricType();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("metricCode", metric.getMetricCode());
        result.put("metricType", type);
        result.put("totalCount", answers.size());
        result.put("validCount", valid);
        result.put("computedAt", new Date());
        // 按指标类型计算：2=回收量，3=有效率（有效数/总数×100），其余=满意度均值
        if (type == 2) {
            result.put("value", (long) answers.size());
        } else if (type == 3) {
            result.put("value", answers.isEmpty() ? null
                : BigDecimal.valueOf(valid).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(answers.size()), 2, RoundingMode.HALF_UP));
        } else {
            // 默认口径：满意度分值均值（忽略未打分答卷）
            BigDecimal sum = BigDecimal.ZERO;
            int count = 0;
            for (SurveyAnswer a : answers) {
                if (a.getSatisfactionScore() != null) {
                    sum = sum.add(a.getSatisfactionScore());
                    count++;
                }
            }
            result.put("value", count == 0 ? null : sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP));
        }
        return result;
    }

    /**
     * 校验指标口径入参（编码必填与唯一性）
     */
    private void validate(SurveyMetricDto dto) {
        if (dto == null || StringUtils.isBlank(dto.getMetricCode())) {
            throw new ServiceException("指标编码不能为空");
        }
        if (dto.getId() == null) {
            // 新增场景：校验编码唯一性并填充默认版本号
            Long count = baseMapper.selectCount(Wrappers.<SurveyMetric>lambdaQuery()
                .eq(SurveyMetric::getMetricCode, dto.getMetricCode()));
            if (count != null && count > 0) {
                throw new ServiceException("指标编码已存在: " + dto.getMetricCode());
            }
            if (dto.getVersionNo() == null) {
                dto.setVersionNo(1);
            }
        }
    }
}
