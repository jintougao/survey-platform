package org.dromara.survey.engine.question;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 答案回显视图对象（handler.render 返回值）
 * <p>displayText 为统一展示文本（已按 RenderContext.lang 本地化），data 为题型结构化回显，files 为文件题附件入口。</p>
 */
@Data
public class AnswerRenderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用于前端展示的文本（已按 RenderContext.lang 本地化）
     */
    private String displayText;

    /**
     * 结构化回显（矩阵行/列、级联各级 label、排序顺序等）
     */
    private Map<String, Object> data;

    /**
     * 文件题附件回显
     */
    private List<FileItem> files;

    @Data
    public static class FileItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long fileId;
        private String fileName;
        private Long size;
        private String url;
    }
}
