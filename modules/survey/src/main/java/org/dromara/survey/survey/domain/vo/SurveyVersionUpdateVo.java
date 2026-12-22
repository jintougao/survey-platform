package org.dromara.survey.survey.domain.vo;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Size;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 修改问卷版本设置入参 VO
 */
@Data
@AutoMapper(target = SurveyVersionUpdateDto.class, reverseConvertGenerate = false)
public class SurveyVersionUpdateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Size(max = 200, message = "版本备注名长度不能超过{max}个字符")
    private String versionName;

    @Size(max = 200, message = "版本标题长度不能超过{max}个字符")
    private String title;

    private String description;

    @Size(max = 500, message = "封面图URL长度不能超过{max}个字符")
    private String coverImage;

    private Integer anonymous;
    private Integer oneResponse;
    private Integer limitScope;
    private Integer answerMode;
    private Integer bizKeyType;
    private Date startTime;
    private Date endTime;
    private JsonNode layoutJson;
    private Integer anonymityLevel;
    private Integer timeMode;
    private Integer startMode;
    private Integer cycleType;
    private Integer afterSubmitMode;

    @Size(max = 1000, message = "感谢语长度不能超过{max}个字符")
    private String thanksText;

    @Size(max = 500, message = "外链地址长度不能超过{max}个字符")
    private String redirectUrl;

    @Size(max = 200, message = "跳转按钮文案长度不能超过{max}个字符")
    private String redirectText;

    private Integer redirectDelaySeconds;
    private Integer allowDraft;
    private Integer allowViewAfterSubmit;
    private Integer modifyWindow;
    private JsonNode uniqueFields;
    private Integer dailyLimit;
    private Integer totalLimit;
    private JsonNode rateLimitJson;
    private Integer minDurationSeconds;
    private Integer autoDispatch;
    private JsonNode dispatchDefaultJson;
    private Integer defaultLang;
    private List<Integer> supportLangs;
}
