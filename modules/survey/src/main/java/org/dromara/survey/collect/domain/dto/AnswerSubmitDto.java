package org.dromara.survey.collect.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 答卷提交 DTO
 */
@Data
public class AnswerSubmitDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 投放链接编号（入口码，可选） */
    private String linkNo;
    /** 作答时长（秒） */
    private Integer durationSeconds;
    /** 提交语言编码 */
    private Integer submitLang;
    /** 就诊科室ID */
    private Long visitDeptId;
    /** 就诊科室名称 */
    private String visitDeptName;
    /** 就诊类型：1门诊 2住院 */
    private Integer visitType;
    /** 业务唯一键（如就诊号、工号） */
    private String bizKey;
    /** 业务流水号 */
    private String bizSerial;
    /** 批次号 */
    private String batchNo;
    /** 设备令牌（匿名设备识别种子） */
    private String deviceToken;
    /** 作答明细列表 */
    private List<AnswerItemDto> answers;
}
