package org.dromara.survey.engine.question;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 题目统计视图对象（handler.stat 返回值）
 * <p>字段口径见《问卷题目架构设计》§5.7 / §6.4。</p>
 */
@Data
public class QuestionStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目ID（版本题目ID，由调用方回填）
     */
    private Long questionId;

    /**
     * 题型枚举值
     */
    private Integer questionType;

    /**
     * 作答人数
     */
    private Long answeredCount;

    /**
     * 选项分布（单选/多选/下拉/评分选项量表）
     */
    private List<OptionStat> optionStats;

    /**
     * 评分均值（数值量表 / 选项量表）
     */
    private BigDecimal avg;

    /**
     * 评分最小值
     */
    private BigDecimal min;

    /**
     * 评分最大值
     */
    private BigDecimal max;

    /**
     * 评分分布（value=评分数值或选项分值）
     */
    private List<DistributionItem> distribution;

    /**
     * 多空填空统计占位（本期不做结构化聚合）
     */
    private List<Object> multiBlankStats;

    /**
     * 矩阵统计（按行 × 列计数）
     */
    private List<MatrixStat> matrixStats;

    /**
     * 级联统计（逐级分布）
     */
    private List<CascadeStat> cascadeStats;

    /**
     * 排序统计
     */
    private List<RankingStat> rankingStats;

    /**
     * 文件题统计（仅附件计数）
     */
    private FileStat fileStats;

    @Data
    public static class OptionStat implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String key;
        private String label;
        private BigDecimal score;
        private Long count;
    }

    @Data
    public static class DistributionItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private BigDecimal value;
        private Long count;
    }

    @Data
    public static class MatrixStat implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String rowKey;
        private String rowLabel;
        private Long answerCount;
        private List<MatrixCell> cells;
        private BigDecimal avgScore;
    }

    @Data
    public static class MatrixCell implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String colKey;
        private String colLabel;
        private Long count;
    }

    @Data
    public static class CascadeStat implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String levelKey;
        private String levelLabel;
        private List<ValueCount> values;
    }

    @Data
    public static class ValueCount implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String key;
        private String label;
        private Long count;
    }

    @Data
    public static class RankingStat implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private String key;
        private String label;
        private BigDecimal avgRank;
        private Long firstPlaceCount;
        private Long rankedCount;
    }

    @Data
    public static class FileStat implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Long answeredCount;
        private Long totalFiles;
    }
}
