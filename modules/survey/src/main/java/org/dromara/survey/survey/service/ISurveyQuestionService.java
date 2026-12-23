package org.dromara.survey.survey.service;

import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.QuestionContentDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateLogicRuleDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionQuestionDto;
import org.dromara.survey.survey.domain.dto.VersionQuestionDto;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 问卷版本题目与逻辑规则 Service（题目域：survey_version_question / question / survey_logic_rule）
 * <p>题目库内容与卷内关系行分离；编辑被引用题目的内容按写时复制（COW）自动新建题目行并重绑当前关系行。</p>
 */
public interface ISurveyQuestionService {

    /**
     * 配置问卷题目（保存或更新）：id 为空时新增（无 questionId 则新建题目库行，否则引用已有启用题目）；
     * id 非空时修改/排序（题目内容按引用计数原地更新或写时复制）
     */
    QuestionSaveResultDto saveOrUpdate(Long versionId, QuestionSaveDto dto);

    /**
     * 批量设计问卷题目：同一事务内批量新增/修改题目并全量保存版本逻辑规则
     *
     * @param versionId 版本ID
     * @param dto       题目列表 + 逻辑规则（logicRules 为 null 不改规则；空数组清空）
     * @return 批量保存结果
     */
    QuestionBatchSaveResultDto batchSave(Long versionId, QuestionBatchSaveDto dto);

    /**
     * 删除题目（软删关系行 enable=9；题目库行无其它有效引用时物理删除；同步清理引用该题的逻辑规则与 logic_flag）
     *
     * @param versionId 版本ID
     * @param ids       版本题目ID（关系行ID）集合
     */
    void delete(Long versionId, List<Long> ids);

    /**
     * 版本题目详情列表（关系行卷内配置 + 题目库内容，按题号升序）
     *
     * @param versionId       版本ID
     * @param includeDisabled true=含停用题（未删除），false=仅启用题
     */
    List<VersionQuestionDto> listVersionQuestions(Long versionId, boolean includeDisabled);

    /**
     * 查询指定版本题目（关系行 + 题目库内容）
     *
     * @param versionId   版本ID
     * @param relationId  版本题目ID（关系行ID）
     * @param onlyEnabled true=仅启用题；false=未删除即可
     * @return 不存在或条件不符时返回 null
     */
    VersionQuestionDto findVersionQuestion(Long versionId, Long relationId, boolean onlyEnabled);

    /**
     * 查询版本逻辑规则（按规则类型、ID 升序）
     */
    List<LogicRuleDto> listLogicRules(Long versionId);

    /**
     * 全量保存版本逻辑规则（仅草稿/已驳回版本；配置态冲突校验；同步 logic_flag）
     */
    void saveLogicRules(Long versionId, List<LogicRuleSaveDto> rules);

    /**
     * 复制源版本逻辑规则到目标版本（按新旧关系行ID重映射）
     */
    void copyLogicRules(Long sourceVersionId, Long targetVersionId, Long surveyId,
                        Integer targetVersionNo, Map<Long, Long> relationIdMap);

    /**
     * 清空版本逻辑规则并重置 logic_flag
     */
    void clearLogicRules(Long versionId);

    /**
     * 提交审批前的题目与逻辑规则配置校验（不含版本设置）
     */
    void validateQuestionConfigForSubmit(Long versionId);

    /**
     * 复制源版本题目关系行到目标版本（共享 question_id），返回 旧关系ID → 新关系ID 映射
     */
    Map<Long, Long> copyVersionRelations(Long sourceVersionId, Long targetVersionId, Long surveyId,
                                         Integer targetVersionNo);

    /**
     * 清空版本题目关系行（物理删除），并回收失去引用的题目库行
     */
    void clearVersionRelations(Long versionId);

    /**
     * 统计版本启用题目数
     */
    long countEnabledQuestions(Long versionId);

    /**
     * 模板快照题目复制到问卷版本：克隆题目库行 + 插入版本题目关系行
     *
     * @param questions       模板版本题目列表（快照）
     * @param surveyId        问卷ID
     * @param targetVersionId 目标版本ID
     * @param targetVersionNo 目标版本号
     * @return 旧模板题目关系ID → 新版本题目关系ID 映射
     */
    Map<Long, Long> copyTemplateQuestions(List<SurveyTemplateVersionQuestionDto> questions, Long surveyId,
                                          Long targetVersionId, Integer targetVersionNo);

    /**
     * 带出模板逻辑规则到问卷版本（按新旧关系行ID重映射）
     */
    void copyTemplateLogicRules(List<SurveyTemplateLogicRuleDto> rules, Long surveyId, Long targetVersionId,
                                Integer targetVersionNo, Map<Long, Long> relationIdMap);

    /**
     * 追加初始题目（题号缺省时按版本当前最大题号顺延）
     */
    void appendInitialQuestions(Long versionId, List<QuestionSaveDto> questions);

    /**
     * 彻底删除问卷下全部版本题目关系行与逻辑规则，并回收失去引用的题目库行
     */
    void deleteBySurvey(Long surveyId);

    /**
     * 解析并落库题目库内容（新增 / 引用 / 编辑含写时复制），返回最终 question_id
     *
     * @param existingQuestionId 当前关系行已关联的题目库ID；为空表示新增题目
     * @param dto                题目保存入参
     * @return 最终 question_id
     */
    Long resolveQuestionContent(Long existingQuestionId, QuestionSaveDto dto);

    /**
     * 物理删除已失去全部有效引用的题目库行（含题目译文）
     */
    void deleteUnreferencedQuestions(Collection<Long> questionIds);

    /**
     * 批量查询题目库内容
     */
    Map<Long, QuestionContentDto> getQuestionContents(Collection<Long> questionIds);

    /**
     * 校验题目库题目可被模板引用（存在、启用、可见）
     */
    void validateTemplateQuestionReusable(Long questionId, Integer questionNo);
}
