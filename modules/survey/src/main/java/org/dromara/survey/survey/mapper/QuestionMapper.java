package org.dromara.survey.survey.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.service.dto.QuestionDto;

/**
 * 题目库 Mapper
 */
public interface QuestionMapper extends BaseMapperPlus<Question, QuestionDto> {

    /**
     * 统计题目在模板版本题目关系表中的引用数（写时复制 refcount 的一部分）
     */
    @Select("select count(1) from survey_template_version_question where question_id = #{questionId}")
    long countTemplateReferences(@Param("questionId") Long questionId);
}
