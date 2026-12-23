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

    /**
     * 版本备注名
     */
    @Size(max = 200, message = "版本备注名长度不能超过{max}个字符")
    private String versionName;

    /**
     * 版本标题快照
     */
    @Size(max = 200, message = "版本标题长度不能超过{max}个字符")
    private String title;

    /**
     * 问卷说明（富文本）
     */
    private String description;

    /**
     * 封面快照URL
     */
    @Size(max = 500, message = "封面图URL长度不能超过{max}个字符")
    private String coverImage;

    /**
     * 1匿名作答 0实名作答
     */
    private Integer anonymous;
    /**
     * 一人一次：1是 0否
     */
    private Integer oneResponse;
    /**
     * 1整问卷 2按版本 3按就诊批次(biz_key) 4按调查批次(batch_no)
     */
    private Integer limitScope;
    /**
     * 1单次提交不可修改 2可覆盖
     */
    private Integer answerMode;
    /**
     * 0无 1门诊号 2住院号 3工号 4自定义
     */
    private Integer bizKeyType;
    /**
     * 采集窗口开始时间
     */
    private Date startTime;
    /**
     * 采集窗口结束时间
     */
    private Date endTime;
    /**
     * 画布布局JSON（前端协议，后端透明存储）
     */
    private JsonNode layoutJson;
    /**
     * 1完全匿名 2半匿名 3可追溯实名
     */
    private Integer anonymityLevel;
    /**
     * 1长期 2周期性 3一次性
     */
    private Integer timeMode;
    /**
     * 1审批通过后开始 2定时开始
     */
    private Integer startMode;
    /**
     * 1周 2月 3季 4年（time_mode=2）
     */
    private Integer cycleType;
    /**
     * 1感谢语 2外链跳转 3医生表扬
     */
    private Integer afterSubmitMode;

    /**
     * 结束页感谢语
     */
    @Size(max = 1000, message = "感谢语长度不能超过{max}个字符")
    private String thanksText;

    /**
     * 外链地址（仅 http/https）
     */
    @Size(max = 500, message = "外链地址长度不能超过{max}个字符")
    private String redirectUrl;

    /**
     * 跳转按钮文案
     */
    @Size(max = 200, message = "跳转按钮文案长度不能超过{max}个字符")
    private String redirectText;

    /**
     * 跳转倒计时（秒）
     */
    private Integer redirectDelaySeconds;
    /**
     * 允许断点续答
     */
    private Integer allowDraft;
    /**
     * 允许提交后查看已填答案
     */
    private Integer allowViewAfterSubmit;
    /**
     * 1关闭收集前 2三天 3一周 4一月 5无限制（answer_mode=2 时生效）
     */
    private Integer modifyWindow;
    /**
     * JSON:["outpatient_visit_no","outpatient_bill_no",...]
     */
    private JsonNode uniqueFields;
    /**
     * 每日提交上限（0=不限）
     */
    private Integer dailyLimit;
    /**
     * 每人总答题上限（0=不限）
     */
    private Integer totalLimit;
    /**
     * 版本级防刷参数（覆盖全局 survey.rate-limit.*）
     */
    private JsonNode rateLimitJson;
    /**
     * 最短合理时长（秒，0=不判定）
     */
    private Integer minDurationSeconds;
    /**
     * 0不自动下发 1审批通过后立即 2定时/条件下发
     */
    private Integer autoDispatch;
    /**
     * 投放默认配置预填（JSON）
     */
    private JsonNode dispatchDefaultJson;
    /**
     * 默认语言枚举：0简体中文 1繁体中文 2英文 3韩文 4日文
     */
    private Integer defaultLang;
    /**
     * 支持语言JSON整型数组:[0,1,2]（须含 default_lang） <p>DB 为 varchar/longtext JSON 串，经 JacksonTypeHandler 映射为 List&lt;Integer&gt;。</p>
     */
    private List<Integer> supportLangs;
}
