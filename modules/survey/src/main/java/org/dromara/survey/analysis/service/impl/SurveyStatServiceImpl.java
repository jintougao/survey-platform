package org.dromara.survey.analysis.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.survey.analysis.service.ISurveyStatService;
import org.dromara.survey.analysis.domain.dto.SurveyStatDto;
import org.dromara.survey.collect.domain.SurveyAnswer;
import org.dromara.survey.collect.domain.SurveyAnswerDetail;
import org.dromara.survey.collect.mapper.SurveyAnswerDetailMapper;
import org.dromara.survey.collect.mapper.SurveyAnswerMapper;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionStatVo;
import org.dromara.survey.engine.question.QuestionValidator;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 问卷统计服务实现
 */
@Service
@RequiredArgsConstructor
public class SurveyStatServiceImpl implements ISurveyStatService {

    private final SurveyInfoMapper surveyInfoMapper;
    private final SurveyVersionMapper versionMapper;
    private final SurveyVersionQuestionMapper relationMapper;
    private final QuestionMapper questionMapper;
    private final SurveyAnswerMapper answerMapper;
    private final SurveyAnswerDetailMapper detailMapper;
    private final QuestionValidator questionValidator;

    /**
     * 按问卷/版本统计（versionId 为空取当前生效版本）
     */
    @Override
    public SurveyStatDto stat(Long surveyId, Long versionId) {
        SurveyInfo survey = surveyInfoMapper.selectById(surveyId);
        if (survey == null) {
            throw new ServiceException("问卷不存在");
        }
        // 版本确定顺序：显式指定 > 当前生效版本 > 最新版本号回退
        SurveyVersion version;
        if (versionId != null) {
            version = versionMapper.selectById(versionId);
        } else if (survey.getActiveVersionId() != null) {
            version = versionMapper.selectById(survey.getActiveVersionId());
        } else {
            version = versionMapper.selectOne(Wrappers.<SurveyVersion>lambdaQuery()
                .eq(SurveyVersion::getSurveyId, surveyId)
                .orderByDesc(SurveyVersion::getVersionNo)
                .last("limit 1"));
        }
        if (version == null) {
            throw new ServiceException("版本不存在");
        }
        // 查询版本下启用的题目关系，按题号升序
        List<SurveyVersionQuestion> relations = relationMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, version.getId())
                .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode())
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        // 批量加载题目定义，避免循环查库
        Map<Long, Question> questionMap = new HashMap<>();
        if (!relations.isEmpty()) {
            List<Long> qids = relations.stream().map(SurveyVersionQuestion::getQuestionId).distinct().toList();
            questionMapper.selectBatchIds(qids).forEach(q -> questionMap.put(q.getId(), q));
        }
        // 仅统计未删除且已提交的答卷
        List<SurveyAnswer> answers = answerMapper.selectList(Wrappers.<SurveyAnswer>lambdaQuery()
            .eq(SurveyAnswer::getSurveyId, surveyId)
            .eq(SurveyAnswer::getVersionId, version.getId())
            .eq(SurveyAnswer::getEnable, 0)
            .eq(SurveyAnswer::getStatus, 1));
        long validCount = answers.stream().filter(a -> Integer.valueOf(1).equals(a.getValidFlag())).count();
        // 题目统计与满意度/作答时长均值仅使用有效答卷（§3.7.5 统一口径）
        List<SurveyAnswer> validAnswers = answers.stream()
            .filter(a -> Integer.valueOf(1).equals(a.getValidFlag())).toList();
        // 按版本题目关系ID汇总有效答卷的作答明细，供题型引擎统计
        Map<Long, List<AnswerValue>> answersByQuestion = new LinkedHashMap<>();
        if (!validAnswers.isEmpty()) {
            List<Long> answerIds = validAnswers.stream().map(SurveyAnswer::getId).toList();
            for (SurveyAnswerDetail detail : detailMapper.selectList(Wrappers.<SurveyAnswerDetail>lambdaQuery()
                .in(SurveyAnswerDetail::getAnswerId, answerIds))) {
                answersByQuestion.computeIfAbsent(detail.getQuestionId(), k -> new ArrayList<>())
                    .add(new AnswerValue(detail.getAnswerOptions(), detail.getAnswerText(),
                        detail.getRatingValue(), detail.getAnswerJson()));
            }
        }
        // 逐题调用题型引擎计算统计结果（作答按版本题目关系ID匹配）
        List<QuestionStatVo> questionStats = new ArrayList<>();
        for (SurveyVersionQuestion relation : relations) {
            Question q = questionMap.get(relation.getQuestionId());
            if (q == null) {
                continue;
            }
            int type = q.getQuestionType() == null ? 0 : q.getQuestionType();
            QuestionPayload payload = new QuestionPayload(type, q.getOptions(), q.getOptionsSchema(),
                q.getMinValue(), q.getMaxValue(), q.getTextMaxLength(),
                Integer.valueOf(1).equals(relation.getRequired()),
                q.getRatingMode() == null ? 0 : q.getRatingMode());
            QuestionStatVo vo = questionValidator.stat(payload,
                answersByQuestion.getOrDefault(relation.getId(), List.of()));
            vo.setQuestionId(relation.getId());
            questionStats.add(vo);
        }
        SurveyStatDto dto = new SurveyStatDto();
        dto.setSurveyId(surveyId);
        dto.setVersionId(version.getId());
        dto.setVersionNo(version.getVersionNo());
        dto.setTotalCount((long) answers.size());
        dto.setValidCount(validCount);
        // 满意度分值与作答时长仅对有效答卷计算均值
        BigDecimal satisfactionSum = BigDecimal.ZERO;
        int satisfactionCount = 0;
        long durationSum = 0;
        int durationCount = 0;
        for (SurveyAnswer answer : validAnswers) {
            if (answer.getSatisfactionScore() != null) {
                satisfactionSum = satisfactionSum.add(answer.getSatisfactionScore());
                satisfactionCount++;
            }
            if (answer.getDurationSeconds() != null) {
                durationSum += answer.getDurationSeconds();
                durationCount++;
            }
        }
        dto.setAvgSatisfaction(satisfactionCount == 0 ? null
            : satisfactionSum.divide(BigDecimal.valueOf(satisfactionCount), 2, RoundingMode.HALF_UP));
        dto.setAvgDurationSeconds(durationCount == 0 ? null
            : BigDecimal.valueOf(durationSum).divide(BigDecimal.valueOf(durationCount), 2, RoundingMode.HALF_UP));
        dto.setQuestions(questionStats);
        return dto;
    }
}
