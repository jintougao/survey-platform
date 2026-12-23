package org.dromara.survey.engine.question.handler;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.survey.engine.question.AnswerKind;
import org.dromara.survey.engine.question.AnswerRenderVo;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.QuestionHandler;
import org.dromara.survey.engine.question.QuestionMeta;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionStatVo;
import org.dromara.survey.engine.question.QuestionSupport;
import org.dromara.survey.engine.question.RenderContext;

import java.util.List;

/**
 * 文本类题型基类（长文本 3 / 短文本 5）
 */
public abstract class AbstractTextHandler implements QuestionHandler {

    private final int type;
    private final String code;
    private final String label;
    private final int defaultMaxLength;

    /**
     * 构造文本题处理器
     */
    protected AbstractTextHandler(int type, String code, String label, int defaultMaxLength) {
        this.type = type;
        this.code = code;
        this.label = label;
        this.defaultMaxLength = defaultMaxLength;
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return type;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(type, code, label, AnswerKind.TEXT, true);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        if (!QuestionSupport.isBlank(payload.options())) {
            throw new ServiceException("文本题不支持选项");
        }
        if (!QuestionSupport.isBlank(payload.optionsSchema())) {
            throw new ServiceException("文本题不支持 optionsSchema");
        }
        int maxLength = payload.textMaxLength() == null ? defaultMaxLength : payload.textMaxLength();
        if (maxLength < 1 || maxLength > 2000) {
            throw new ServiceException("文本最大长度须在1~2000之间");
        }
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        String text = answer == null ? null : answer.text();
        if (text == null || text.isBlank()) {
            QuestionSupport.requireAnswered(payload, false, "请填写答案");
            return;
        }
        int maxLength = payload.textMaxLength() == null ? defaultMaxLength : payload.textMaxLength();
        if (text.length() > maxLength) {
            throw new ServiceException("文本长度不能超过" + maxLength + "个字符");
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                if (answer != null && answer.text() != null && !answer.text().isBlank()) {
                    answered++;
                }
            }
        }
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(type);
        vo.setAnsweredCount(answered);
        return vo;
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        AnswerRenderVo vo = new AnswerRenderVo();
        vo.setDisplayText(answer == null || answer.text() == null ? "" : answer.text());
        return vo;
    }
}
