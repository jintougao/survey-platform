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

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 问卷ID */
    private Long surveyId;
    /** 版本ID（草稿只对当前生效版本有效） */
    private Long versionId;
    /** 唯一键:S:{surveyId}:V:{versionId}:U:{userId}|A:{anonKey} */
    private String draftKey;
    /** 实名用户ID（匿名时为空） */
    private Long userId;
    /** 匿名键（匿名时填；不返回管理端） */
    private String anonKey;
    /** 草稿答案JSON(与提交answers同构,允许部分答案) */
    private String answersJson;
    /** 客户端IP（仅审计/限频） */
    private String clientIp;
    /** 保存次数（参考） */
    private Integer saveCount;
    /** 过期时间（最近保存时间+survey.draft.expire-hours） */
    private Date expireTime;
    /** 创建时间 */
    private Date createTime;
    /** 最近保存时间 */
    private Date updateTime;
}
