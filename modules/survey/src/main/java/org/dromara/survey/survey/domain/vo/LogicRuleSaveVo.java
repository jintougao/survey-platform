package org.dromara.survey.survey.domain.vo;

import jakarta.validation.constraints.Size;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 逻辑规则保存入参 VO
 */
@Data
@AutoMapper(target = LogicRuleSaveDto.class, reverseConvertGenerate = false)
public class LogicRuleSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则类型：1跳题 2选项关联 3题目关联
     */
    private Integer ruleType;

    /**
     * 规则名称/说明
     */
    @Size(max = 200, message = "规则名称长度不能超过{max}个字符")
    private String ruleName;

    /**
     * 源题目ID（版本题目ID，须为选择型0/1/4）
     */
    private Long srcQuestionId;
    /**
     * 源题目序号（批量保存时可按题号引用新增题目：srcQuestionId 为空时按 srcQuestionNo 解析）
     */
    private Integer srcQuestionNo;
    /**
     * 触发选项JSON数组，如 ["A","B"]；选项关联可空
     */
    private List<String> srcOptionKeys;
    /**
     * 目标题目ID（版本题目ID）；跳题直接结束时为空
     */
    private Long targetQuestionId;
    /**
     * 目标题目序号（批量保存时可按题号引用新增题目：targetQuestionId 为空时按 targetQuestionNo 解析）
     */
    private Integer targetQuestionNo;
    /**
     * 仅跳题：1直接结束问卷 0否
     */
    private Integer jumpEndFlag;
}
