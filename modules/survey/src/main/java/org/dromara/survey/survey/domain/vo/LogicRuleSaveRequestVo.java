package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 逻辑规则全量保存入参 VO：{ "rules": LogicRuleSaveVo[] }
 */
@Data
public class LogicRuleSaveRequestVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 待保存的逻辑规则列表
     */
    private List<LogicRuleSaveVo> rules;
}
