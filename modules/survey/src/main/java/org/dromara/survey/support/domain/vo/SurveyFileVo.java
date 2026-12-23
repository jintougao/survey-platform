package org.dromara.survey.support.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.support.domain.dto.SurveyFileDto;

/**
 * SurveyFile VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyFileDto.class)
public class SurveyFileVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID（对外即fileId）
     */
    private Long id;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 版本ID
     */
    private Long versionId;
    /**
     * 版本题目ID（survey_version_question.id；文件上传题）
     */
    private Long questionId;
    /**
     * 绑定答卷ID（空=临时文件）
     */
    private Long answerId;
    /**
     * 原始文件名（去除路径分隔符）
     */
    private String fileName;
    /**
     * 文件大小（字节）
     */
    private Long fileSize;
    /**
     * 小写扩展名
     */
    private String ext;
    /**
     * 内容类型
     */
    private String mimeType;
    /**
     * 对象存储Key(私有桶),不存公网URL
     */
    private String objectKey;
    /**
     * 内容摘要SHA-256（完整性/去重参考）
     */
    private String sha256;
    /**
     * 实名上传人ID（匿名模式为空）
     */
    private Long uploaderId;
    /**
     * 匿名上传者键（匿名模式）
     */
    private String uploaderAnonKey;
    /**
     * 0临时 1已绑定 9已删除
     */
    private Integer status;
    /**
     * 上传时间
     */
    private Date createTime;
    /**
     * 绑定/状态变更时间
     */
    private Date updateTime;
    /**
     * 1题目附件 2工单附件 3表扬附件 4报告PDF 5导入文件 6外观素材
     */
    private Integer bizType;
    /**
     * 关联业务主键（工单ID/表扬ID/报告ID/批次ID等）
     */
    private Long bizId;
}
