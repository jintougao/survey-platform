package org.dromara.survey.survey.service;

import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;

import java.util.List;

/**
 * 问卷版本题目维护 Service（问卷域）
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
}
