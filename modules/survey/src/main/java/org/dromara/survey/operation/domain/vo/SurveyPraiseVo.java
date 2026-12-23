package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.domain.dto.SurveyPraiseDto;

/**
 * SurveyPraise VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyPraiseDto.class)
public class SurveyPraiseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 1 感谢信 2 锦旗 3 退红包 4 口头表扬 5 线上表扬
     */
    private Integer praiseType;
    /**
     * 1 线上归集 2 线下登记
     */
    private Integer source;
    /**
     * 送花 / 感谢语 / 问卷开放题 / 线上感谢语 / 线下登记
     */
    private String sourceDetail;
    /**
     * 表扬科室 id
     */
    private Long targetDeptId;
    /**
     * 表扬科室名称
     */
    private String targetDeptName;
    /**
     * 表扬对象（人员/集体名称）
     */
    private String targetPerson;
    /**
     * 可关联员工档案（可空）
     */
    private Long targetPersonId;
    /**
     * 发生时间
     */
    private Date occurTime;
    /**
     * 内容摘要（患者原话/事件经过）
     */
    private String content;
    /**
     * 附件 JSON
     */
    private String attachments;
    /**
     * 1 由 AI 识别预填 0 手工
     */
    private Integer aiExtracted;
}
