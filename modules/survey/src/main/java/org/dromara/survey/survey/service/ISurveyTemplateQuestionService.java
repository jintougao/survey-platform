package org.dromara.survey.survey.service;

import org.dromara.survey.survey.service.dto.QuestionSaveDto;
import org.dromara.survey.survey.service.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionDto;

import java.util.List;

/**
 * 模板版本题目与版本设置维护 Service（仅草稿版本可编辑）
 * <p>题目库内容与模板版本关系行分离；编辑被引用题目的内容按写时复制自动新建题目行并重绑当前关系行。</p>
 */
public interface ISurveyTemplateQuestionService {

    /**
     * 模板题目新增：新建题目库行或引用已有启用可见题目，并插入模板版本题目关系行
     */
    QuestionSaveResultDto add(Long versionId, QuestionSaveDto dto);

    /**
     * 模板题目修改/排序：卷内配置改关系行；题目内容编辑按写时复制
     */
    QuestionSaveResultDto update(Long versionId, QuestionSaveDto dto);

    /**
     * 模板题目删除（软删关系行 enable=9，不删题目库行）
     */
    void delete(Long versionId, List<Long> ids);

    /**
     * 修改模板版本设置（仅草稿；含默认作答设置与 layoutJson）
     */
    void updateVersionSettings(Long versionId, SurveyTemplateVersionDto dto);
}
