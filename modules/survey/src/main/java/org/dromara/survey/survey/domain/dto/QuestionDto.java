package org.dromara.survey.survey.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.Question;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 题目库 DTO
 */
@Data
@AutoMapper(target = Question.class)
public class QuestionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID（题目库题目ID） */
    private Long id;
    /** 0单选 1多选 2评分 3长文本 4下拉 5短文本 6多空填空 7矩阵 8级联 9排序 10文件上传 */
    private Integer questionType;
    /** 评分题量表模式（仅question_type=2）：0数值量表（options_schema内min/max/step/labels） 1选项量表（options每项带score，不同选项不同分值） */
    private Integer ratingMode;
    /** 题目语言类型枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（本行基础字段为源语言文案；其他语言译文见question_text） */
    private Integer lang;
    /** 题目标题（源语言） */
    private String questionTitle;
    /** 题干（富文本） */
    private String questionText;
    /** 填写提示（作答页输入引导/占位文案） */
    private String fillHint;
    /** 选择题选项JSON：[{"key":"A","label":"满意","score":5}];排序题存候选项;评分题(rating_mode=1)每项score为分值（不同选项不同分值）;选项可带visibleRule做参数过滤 */
    private String options;
    /** 复杂题型契约JSON(形状由各题型handler定义):评分(rating_mode=0){min,max,step,labels?};多空[{subKey,label,required,type,maxLength}];矩阵{rows,cols,mode};级联{levels,options,minDepth,requireFullPath};排序{allowPartial,minRanked};文件{minCount,maxCount,maxSizeMB,accept} */
    private String optionsSchema;
    /** 文本/填空最大长度：长文本默认2000，短文本默认200 */
    private Integer textMaxLength;
    /** 评分题最小值（数值量表取options_schema.min；选项量表取选项score最小值；保存时同步，便于查询/统计归一） */
    private BigDecimal minValue;
    /** 评分题最大值即该题满分（数值量表取options_schema.max；选项量表取选项score最大值；保存时同步，便于查询/统计归一） */
    private BigDecimal maxValue;
    /** 可见范围：1全院通用 2本科室私有（按归属科室可见） */
    private Integer belongScope;
    /** 归属科室ID（belong_scope=2 时生效；空=全院） */
    private Long deptId;
    /** 归属科室名称（冗余快照） */
    private String deptName;
    /** 关联科室ID（可选，题目库级单值关联） */
    private Long relatedDeptId;
    /** 启用状态：0启用 1停用 9删除（停用/删除后不可被新引用，不影响既有引用） */
    private Integer enable;
    /** 创建人ID */
    private Long creator;
    /** 创建时间 */
    private Date createTime;
    /** 更新人ID */
    private Long updater;
    /** 更新时间 */
    private Date updateTime;
}
