package org.dromara.survey.collect.domain.vo;

import lombok.Data;
import org.dromara.survey.survey.domain.vo.LogicRuleVo;
import org.dromara.survey.survey.domain.vo.SurveyTextVo;
import org.dromara.survey.survey.domain.vo.VersionQuestionVo;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
public class AppSurveyDetailVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 当前生效版本ID
     */
    private Long versionId;
    /**
     * 版本号（递增，从1开始）
     */
    private Integer versionNo;
    /**
     * 版本标题快照
     */
    private String title;
    /**
     * 问卷说明（富文本）
     */
    private String description;
    /**
     * 封面快照URL
     */
    private String coverImage;
    /**
     * 1匿名作答 0实名作答
     */
    private Integer anonymous;
    /**
     * 1完全匿名 2半匿名 3可追溯实名
     */
    private Integer anonymityLevel;
    /**
     * 1整问卷 2按版本 3按就诊批次(biz_key) 4按调查批次(batch_no)
     */
    private Integer limitScope;
    /**
     * 1单次提交不可修改 2可覆盖
     */
    private Integer answerMode;
    /**
     * 允许断点续答
     */
    private Integer allowDraft;
    /**
     * 允许提交后查看已填答案
     */
    private Integer allowViewAfterSubmit;
    /**
     * 1感谢语 2外链跳转 3医生表扬
     */
    private Integer afterSubmitMode;
    /**
     * 结束页感谢语
     */
    private String thanksText;
    /**
     * 外链地址（仅 http/https）
     */
    private String redirectUrl;
    /**
     * 跳转按钮文案
     */
    private String redirectText;
    /**
     * 跳转倒计时（秒）
     */
    private Integer redirectDelaySeconds;
    /**
     * 最短合理时长（秒，0=不判定）
     */
    private Integer minDurationSeconds;
    /**
     * 默认语言枚举：0简体中文 1繁体中文 2英文 3韩文 4日文
     */
    private Integer defaultLang;
    /**
     * 支持的语言编码列表
     */
    private List<Integer> supportedLangs;
    /**
     * 本次渲染语言编码
     */
    private Integer currentLang;
    /**
     * 画布布局JSON（前端协议，后端透明存储）
     */
    private String layoutJson;
    /**
     * 题目列表（含 C 端渲染结构）
     */
    private List<VersionQuestionVo> questions;
    /**
     * 逻辑规则列表
     */
    private List<LogicRuleVo> logicRules;
    /**
     * 多语言文本增量（非默认语言时下发）
     */
    private Map<Integer, List<SurveyTextVo>> texts;
    /**
     * 多语言文本是否降级为部分语言：1是 0否
     */
    private Boolean textsPartial;
}
