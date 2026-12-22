package org.dromara.survey.support.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.support.domain.SurveyFile;

/**
 * survey_file DTO
 */
@Data
@AutoMapper(target = SurveyFile.class)
public class SurveyFileDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private Long questionId;
    private Long answerId;
    private String fileName;
    private Long fileSize;
    private String ext;
    private String mimeType;
    private String objectKey;
    private String sha256;
    private Long uploaderId;
    private String uploaderAnonKey;
    private Integer status;
    private Date createTime;
    private Date updateTime;
    private Integer bizType;
    private Long bizId;
}
