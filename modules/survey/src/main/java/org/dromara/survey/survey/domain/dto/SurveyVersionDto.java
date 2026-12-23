package org.dromara.survey.survey.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.SurveyVersion;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 问卷版本 DTO（服务层传输对象，对应 survey_version）
 */
@Data
@AutoMapper(target = SurveyVersion.class)
public class SurveyVersionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 问卷ID
     */
    private Long surveyId;

    /**
     * 版本号
     */
    private Integer versionNo;

    /**
     * 版本备注名
     */
    private String versionName;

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
     * 0草稿 1待审批 2生效 3已驳回 4已被替代 5已下线 9已删除
     */
    private Integer status;

    /**
     * 1匿名作答 0实名作答
     */
    private Integer anonymous;

    /**
     * 一人一次：1是 0否
     */
    private Integer oneResponse;

    /**
     * 1整问卷 2按版本 3按就诊批次 4按调查批次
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
     * 题目数冗余
     */
    private Integer questionCount;

    /**
     * 答卷数冗余
     */
    private Integer submitCount;

    /**
     * 生效时间
     */
    private Date approvedTime;

    /**
     * 默认语言枚举码
     */
    private Integer defaultLang;

    /**
     * 支持语言枚举码集合
     */
    private List<Integer> supportLangs;

    /**
     * 画布布局 JSON（版本设置）
     */
    private String layoutJson;

    /**
     * 创建人ID
     */
    private Long creator;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新人ID
     */
    private Long updater;

    /**
     * 更新时间
     */
    private Date updateTime;
}
