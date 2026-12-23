package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.dto.SurveyEmployeeDto;

/**
 * SurveyEmployee VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyEmployeeDto.class)
public class SurveyEmployeeVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 工号（唯一）
     */
    private String empNo;
    /**
     * 姓名
     */
    private String name;
    /**
     * 科室 id
     */
    private Long deptId;
    /**
     * 科室名称
     */
    private String deptName;
    /**
     * 岗位
     */
    private String postName;
    /**
     * 职称：正高/副高/中级/初级
     */
    private String title;
    /**
     * 手机号（脱敏）
     */
    private String phone;
    /**
     * 0 在职 1 调岗 2 离职（调岗/离职不纳入当期投放）
     */
    private Integer status;
    /**
     * 答卷数（统计）
     */
    private Integer answerCount;
    /**
     * 同步/导入时间
     */
    private Date syncTime;
}
