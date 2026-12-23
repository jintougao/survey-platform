package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 逻辑规则查询返回 VO：{ "rules": LogicRuleVo[] }
 */
@Data
public class LogicRuleListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 逻辑规则列表
     */
    private List<LogicRuleVo> rules;

}
