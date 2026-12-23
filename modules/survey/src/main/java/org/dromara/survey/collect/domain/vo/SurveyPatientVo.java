package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.dto.SurveyPatientDto;

/**
 * SurveyPatient VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyPatientDto.class)
public class SurveyPatientVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 患者编号（对外展示）
     */
    private String patientNo;
    /**
     * 姓名（脱敏展示）
     */
    private String nameMasked;
    /**
     * 手机号脱敏
     */
    private String phoneMasked;
    /**
     * 手机号哈希（用于合并归集）
     */
    private String phoneHash;
    /**
     * 关联系统用户（答卷 user_id 来源）
     */
    private Long userId;
    /**
     * 归集键：U:{userId} 或 P:{phoneHash}
     */
    private String mergeKey;
    /**
     * 1 答卷自动沉淀 2 手工录入
     */
    private Integer source;
    /**
     * 累计答卷数
     */
    private Integer answerCount;
    /**
     * 最近答卷时间
     */
    private Date lastAnswerTime;
}
