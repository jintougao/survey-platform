package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 题目批量设计入参 VO：同时新增/修改题目并保存题目间逻辑关系
 */
@Data
@AutoMapper(target = QuestionBatchSaveDto.class, reverseConvertGenerate = false)
public class QuestionBatchSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目列表（id 为空新增，非空修改/排序）
     */
    private List<QuestionSaveVo> questions;

    /**
     * 逻辑规则列表（可选；为 null 表示不改规则，空数组表示清空全部）
     */
    private List<LogicRuleSaveVo> logicRules;
}
