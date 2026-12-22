package org.dromara.survey.survey.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.service.dto.SurveyDto;

/**
 * 满意度问卷主表 Mapper
 * <p>
 * 第二个泛型 V 直接声明为服务层 DTO：{@code selectVoPage / selectVoById} 等默认方法
 * 会通过 MapStruct Plus 一步产出 DTO，Service 层无需感知实体转换。
 * </p>
 */
public interface SurveyInfoMapper extends BaseMapperPlus<SurveyInfo, SurveyDto> {

    /**
     * 统计问卷有效答卷数（软删答卷不计）
     */
    @Select("select count(1) from survey_answer where survey_id = #{surveyId} and enable != 9")
    long countAnswers(@Param("surveyId") Long surveyId);

    /**
     * 统计问卷审批中的实例数
     */
    @Select("select count(1) from survey_approval where survey_id = #{surveyId} and status = 0")
    long countPendingApprovals(@Param("surveyId") Long surveyId);
}
