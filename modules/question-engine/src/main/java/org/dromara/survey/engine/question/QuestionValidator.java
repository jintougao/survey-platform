package org.dromara.survey.engine.question;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 题型校验门面：对外统一调用点（定义校验 / 答案校验 / 统计 / 回显 / 题型元数据）
 * <p>见《问卷题目架构设计》§5.1.1；具体逻辑委托给对应题型的 {@link QuestionHandler}。</p>
 */
@Service
public class QuestionValidator {

    private final QuestionHandlerRegistry registry;

    /**
     * 构造题目校验门面
     */
    public QuestionValidator(QuestionHandlerRegistry registry) {
        this.registry = registry;
    }

    /**
     * 校验题目定义
     */
    public void validateDefinition(QuestionPayload payload) {
        registry.get(payload.type()).validateDefinition(payload);
    }

    /**
     * 校验作答内容
     */
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        registry.get(payload.type()).validateAnswer(payload, answer);
    }

    /**
     * 统计题目作答结果
     */
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        return registry.get(payload.type()).stat(payload, answers);
    }

    /**
     * 渲染题目作答回显
     */
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        return registry.get(payload.type()).render(payload, answer, ctx);
    }

    /**
     * 获取指定题型的元数据
     */
    public QuestionMeta meta(int type) {
        return registry.get(type).meta();
    }

    /**
     * 获取全部题型元数据
     */
    public List<QuestionMeta> metas() {
        return registry.all().stream().map(QuestionHandler::meta).toList();
    }
}
