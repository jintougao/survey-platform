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

    private Integer ruleType;

    @Size(max = 200, message = "规则名称长度不能超过{max}个字符")
    private String ruleName;

    private Long srcQuestionId;
    private List<String> srcOptionKeys;
    private Long targetQuestionId;
    private Integer jumpEndFlag;
}
