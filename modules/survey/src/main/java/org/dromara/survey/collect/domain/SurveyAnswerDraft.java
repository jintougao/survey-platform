package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 作答草稿表 survey_answer_draft
 */
@Data
@TableName("survey_answer_draft")
public class SurveyAnswerDraft implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;
    private Long surveyId;
    private Long versionId;
    private String draftKey;
    private Long userId;
    private String anonKey;
    private String answersJson;
    private String clientIp;
    private Integer saveCount;
    private Date expireTime;
    private Date createTime;
    private Date updateTime;
}
