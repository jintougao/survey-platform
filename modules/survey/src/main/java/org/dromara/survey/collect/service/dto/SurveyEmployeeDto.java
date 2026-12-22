package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.SurveyEmployee;

/**
 * survey_employee DTO
 */
@Data
@AutoMapper(target = SurveyEmployee.class)
public class SurveyEmployeeDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String empNo;
    private String name;
    private Long deptId;
    private String deptName;
    private String postName;
    private String title;
    private String phone;
    private Integer status;
    private Integer answerCount;
    private Date syncTime;
}
