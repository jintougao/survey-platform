package org.dromara.survey.survey.service;

import org.dromara.survey.survey.service.dto.QuestionSaveDto;
import org.dromara.survey.survey.service.dto.QuestionSaveResultDto;

import java.util.List;

/**
 * 问卷版本题目维护 Service（问卷域）
 * <p>题目库内容与卷内关系行分离；编辑被引用题目的内容按写时复制（COW）自动新建题目行并重绑当前关系行。</p>
 */
public interface ISurveyQuestionService {

    /**
     * 新增题目：新建题目库行（或引用已有启用题目）并插入版本题目关系行
     *
     * @param versionId 版本ID
     * @param dto       题目内容与卷内配置
     * @return 保存结果（关系行ID / 题目库ID / 题号）
     */
    QuestionSaveResultDto add(Long versionId, QuestionSaveDto dto);

    /**
     * 修改题目：卷内配置直接更新关系行；题目内容编辑按引用计数原地更新或写时复制
     *
     * @param versionId 版本ID
     * @param dto       题目内容与卷内配置（id 为关系行ID）
     * @return 保存结果（写时复制后 questionId 可能变化）
     */
    QuestionSaveResultDto update(Long versionId, QuestionSaveDto dto);

    /**
     * 删除题目（软删关系行 enable=9，不删题目库行；同步清理引用该题的逻辑规则与 logic_flag）
     *
     * @param versionId 版本ID
     * @param ids       版本题目ID（关系行ID）集合
     */
    void delete(Long versionId, List<Long> ids);
}
