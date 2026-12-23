package org.dromara.survey.survey.service;

import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;

import java.util.List;

/**
 * 模板版本题目与版本设置维护 Service（草稿或启用中版本可编辑）
 * <p>题目库内容与模板版本关系行分离；编辑被引用题目的内容按写时复制自动新建题目行并重绑当前关系行。</p>
 */
public interface ISurveyTemplateQuestionService {

    /**
     * 配置模板题目（保存或更新）：按模板ID定位启用版本（可传 versionId 指定版本）。
     * id 为空时新增（新建题目库行或引用已有启用可见题目并插入关系行）；id 非空时修改/排序
     */
    QuestionSaveResultDto saveOrUpdate(Long templateId, Long versionId, QuestionSaveDto dto);

    /**
     * 批量设计模板题目：同一事务内批量新增/修改题目并保存题目间逻辑关系
     *
     * @param templateId 模板ID
     * @param versionId  模板版本ID（可空，缺省取模板启用版本）
     * @param dto        题目列表 + 逻辑规则（logicRules 为 null 不改规则；空数组清空）
     * @return 批量保存结果
     */
    QuestionBatchSaveResultDto batchSave(Long templateId, Long versionId, QuestionBatchSaveDto dto);

    /**
     * 模板题目删除（软删关系行 enable=9；题目库行无其它有效引用时物理删除；同步清理引用该题的逻辑规则）
     */
    void delete(Long templateId, Long versionId, List<Long> ids);

    /**
     * 查询模板版本逻辑规则
     */
    List<LogicRuleDto> listLogicRules(Long versionId);

    /**
     * 全量保存模板版本逻辑规则（仅草稿/启用中模板版本；配置态冲突校验；同步 logic_flag）
     */
    void saveLogicRules(Long versionId, List<LogicRuleSaveDto> rules);

    /**
     * 修改模板版本设置（按模板ID定位启用版本，可传 versionId 指定版本；草稿或启用中）
     */
    void updateVersionSettings(Long templateId, Long versionId, SurveyTemplateVersionDto dto);
}
