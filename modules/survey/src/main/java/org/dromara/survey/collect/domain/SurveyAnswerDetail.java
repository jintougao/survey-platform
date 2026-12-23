package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 答卷明细表 survey_answer_detail
 */
@Data
@TableName("survey_answer_detail")
public class SurveyAnswerDetail implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 答卷头ID */
    private Long answerId;
    /** 版本题目ID（survey_version_question.id） */
    private Long questionId;
    /** 选项键升序逗号串（题型0/1/4；题型2选项量表存所选选项key） */
    private String answerOptions;
    /** 文本/填空答案 */
    private String answerText;
    /** 评分值（题型2：数值量表=作答数值；选项量表=所选选项score，服务端按题目定义计算） */
    private BigDecimal ratingValue;
    /** 是否评分题：1是 0否（题型2；提交时按题目定义快照） */
    private Integer scoreFlag;
    /** 用户得分（评分题：数值量表=rating_value；选项量表=所选选项score；非评分题为空） */
    private BigDecimal userScore;
    /** 该题满分（评分题：数值量表=max_value；选项量表=选项最大score；非评分题为空） */
    private BigDecimal fullScore;
    /** 结构化答案:多空[{subKey,value}];矩阵[{rowKey,values}];级联{path:[...]};排序{order:[...]};文件[{fileId,fileName,size,sha256}];不建索引、不支持结构化检索 */
    private String answerJson;
}
