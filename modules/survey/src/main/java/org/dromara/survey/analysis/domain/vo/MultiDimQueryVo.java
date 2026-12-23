package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.analysis.domain.dto.MultiDimQueryDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 多维统计查询 VO（入参）
 */
@Data
@AutoMapper(target = MultiDimQueryDto.class)
public class MultiDimQueryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 问卷ID集合（为空=全部问卷） */
    private List<Long> surveyIds;
    /** 问卷ID（可空=全部问卷） */
    private Long surveyId;
    /** 科室ID（筛选维度） */
    private Long deptId;
    /** 就诊类型：1门诊 2住院 */
    private Integer visitType;
    /** 统计开始时间 */
    private Date startTime;
    /** 统计结束时间 */
    private Date endTime;
    /** 交叉/对比维度：dept / visitType / question */
    private String dimension;
    /** 版本题目ID（交叉维度为题目时使用） */
    private Long questionId;
}
