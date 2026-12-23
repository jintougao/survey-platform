package org.dromara.survey.survey.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.QuestionText;
import org.dromara.survey.survey.domain.SurveyTemplateVersionQuestion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.QuestionTextMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionQuestionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 题目写时复制（COW）公共支撑
 * <p>供问卷题目、模板题目、题目译文 COW 共用；见《问卷题目架构设计》§3.5、§3.5.3、ADR-18。</p>
 */
@Component
@RequiredArgsConstructor
public class QuestionCowSupport {

    private final QuestionMapper questionMapper;
    private final QuestionTextMapper questionTextMapper;
    private final SurveyVersionQuestionMapper versionQuestionMapper;
    private final SurveyTemplateVersionQuestionMapper templateQuestionMapper;

    /**
     * 统计题目库题目在问卷版本关系表 + 模板版本关系表中的有效（未删除）引用数
     */
    public long countReferences(Long questionId) {
        if (questionId == null) {
            return 0;
        }
        long surveyRefs = versionQuestionMapper.selectCount(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getQuestionId, questionId)
            .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        long templateRefs = templateQuestionMapper.selectCount(Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
            .eq(SurveyTemplateVersionQuestion::getQuestionId, questionId)
            .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        return surveyRefs + templateRefs;
    }

    /**
     * 物理删除已失去全部有效引用的题目库行（含题目译文），仍有问卷/模板引用的题目保留
     */
    public void deleteUnreferencedQuestions(Collection<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return;
        }
        Set<Long> candidates = new HashSet<>();
        for (Long questionId : questionIds) {
            if (questionId != null) {
                candidates.add(questionId);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        Set<Long> referenced = new HashSet<>();
        for (SurveyVersionQuestion relation : versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .select(SurveyVersionQuestion::getQuestionId)
                .in(SurveyVersionQuestion::getQuestionId, candidates)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()))) {
            referenced.add(relation.getQuestionId());
        }
        for (SurveyTemplateVersionQuestion relation : templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .select(SurveyTemplateVersionQuestion::getQuestionId)
                .in(SurveyTemplateVersionQuestion::getQuestionId, candidates)
                .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()))) {
            referenced.add(relation.getQuestionId());
        }
        List<Long> unreferenced = candidates.stream().filter(id -> !referenced.contains(id)).toList();
        if (unreferenced.isEmpty()) {
            return;
        }
        questionTextMapper.delete(Wrappers.<QuestionText>lambdaQuery()
            .in(QuestionText::getQuestionId, unreferenced));
        questionMapper.deleteByIds(unreferenced);
    }

    /**
     * 校验题目库题目可见性（belong_scope=2 本科室私有）
     */
    public void checkVisible(Question question) {
        if (question.getBelongScope() != null && question.getBelongScope() == 2) {
            Long loginDept = LoginHelper.getDeptId();
            if (loginDept != null && !loginDept.equals(question.getDeptId())) {
                throw new ServiceException("题目不可见");
            }
        }
    }

    /**
     * 查询题目库题目全部译文行（含未确认草稿）
     */
    public List<QuestionText> listTexts(Long questionId) {
        return questionTextMapper.selectList(Wrappers.<QuestionText>lambdaQuery()
            .eq(QuestionText::getQuestionId, questionId));
    }

    /**
     * 整行复制题目库译文到新题目行
     */
    public void copyQuestionTexts(Long fromQuestionId, Long toQuestionId) {
        for (QuestionText source : listTexts(fromQuestionId)) {
            QuestionText copied = new QuestionText();
            copied.setQuestionId(toQuestionId);
            copied.setLang(source.getLang());
            copied.setField(source.getField());
            copied.setOptionKey(source.getOptionKey());
            copied.setText(source.getText());
            copied.setTranslateStatus(source.getTranslateStatus());
            SurveyAuditHelper.fillCreate(copied);
            questionTextMapper.insert(copied);
        }
    }

    /**
     * 写时复制：基于源题目行新建题目库题目行（复制题目内容、归属范围/启停与全部译文），返回新题目ID
     */
    public Long forkQuestion(Long sourceQuestionId) {
        return forkQuestion(sourceQuestionId, null);
    }

    /**
     * 写时复制：基于源题目行新建题目库题目行；contentUpdater 可覆写新行的题目内容（编辑场景）
     */
    public Long forkQuestion(Long sourceQuestionId, Consumer<Question> contentUpdater) {
        Question source = questionMapper.selectById(sourceQuestionId);
        if (source == null) {
            throw new ServiceException("题目内容不存在");
        }
        Question copied = new Question();
        copied.setId(null);
        copied.setQuestionType(source.getQuestionType());
        copied.setRatingMode(source.getRatingMode());
        copied.setLang(source.getLang());
        copied.setQuestionTitle(source.getQuestionTitle());
        copied.setQuestionText(source.getQuestionText());
        copied.setFillHint(source.getFillHint());
        copied.setOptions(source.getOptions());
        copied.setOptionsSchema(source.getOptionsSchema());
        copied.setTextMaxLength(source.getTextMaxLength());
        copied.setMinValue(source.getMinValue());
        copied.setMaxValue(source.getMaxValue());
        copied.setBelongScope(source.getBelongScope());
        copied.setDeptId(source.getDeptId());
        copied.setDeptName(source.getDeptName());
        copied.setRelatedDeptId(source.getRelatedDeptId());
        copied.setEnable(source.getEnable() == null ? QuestionEnableEnum.ENABLED.getCode() : source.getEnable());
        if (contentUpdater != null) {
            contentUpdater.accept(copied);
        }
        SurveyAuditHelper.fillCreate(copied);
        questionMapper.insert(copied);
        copyQuestionTexts(source.getId(), copied.getId());
        return copied.getId();
    }

    /**
     * 写时复制后重绑指定问卷版本内所有引用旧题目的关系行
     */
    public void rebindVersionQuestions(Long versionId, Long fromQuestionId, Long toQuestionId) {
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        versionQuestionMapper.update(null, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
            .set(SurveyVersionQuestion::getQuestionId, toQuestionId)
            .set(SurveyVersionQuestion::getUpdater, userId)
            .set(SurveyVersionQuestion::getUpdateTime, now)
            .eq(SurveyVersionQuestion::getVersionId, versionId)
            .eq(SurveyVersionQuestion::getQuestionId, fromQuestionId));
    }

    /**
     * 写时复制后重绑指定模板版本内所有引用旧题目的关系行
     */
    public void rebindTemplateQuestions(Long templateVersionId, Long fromQuestionId, Long toQuestionId) {
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        templateQuestionMapper.update(null, Wrappers.<SurveyTemplateVersionQuestion>lambdaUpdate()
            .set(SurveyTemplateVersionQuestion::getQuestionId, toQuestionId)
            .set(SurveyTemplateVersionQuestion::getUpdater, userId)
            .set(SurveyTemplateVersionQuestion::getUpdateTime, now)
            .eq(SurveyTemplateVersionQuestion::getVersionId, templateVersionId)
            .eq(SurveyTemplateVersionQuestion::getQuestionId, fromQuestionId));
    }
}
