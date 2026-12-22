package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 新建问卷/版本结果 VO
 */
@Data
public class SurveyCreateResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
}
