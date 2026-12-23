package org.dromara.survey.operation.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class PraiseExtractVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 表扬对象科室名称
     */
    private String targetDeptName;
    /**
     * 表扬对象姓名
     */
    private String targetPerson;
    /**
     * 发生时间（文本）
     */
    private String occurTime;
    /**
     * 提炼摘要
     */
    private String summary;
    /**
     * 表扬类型：1服务 2环境 3流程 4其他（按字典）
     */
    private Integer praiseType;
    /**
     * 是否 AI 提取：1是 0否
     */
    private Integer aiExtracted;
}
