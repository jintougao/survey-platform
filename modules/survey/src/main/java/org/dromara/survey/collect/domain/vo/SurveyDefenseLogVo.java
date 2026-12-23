package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.dto.SurveyDefenseLogDto;

/**
 * SurveyDefenseLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDefenseLogDto.class)
public class SurveyDefenseLogVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 问卷 id
     */
    private Long surveyId;
    /**
     * 版本 id（可空）
     */
    private Long versionId;
    /**
     * 入口码（可空）
     */
    private String linkNo;
    /**
     * 来源 IP 哈希（HMAC-SHA256 加盐，不存明文；仅用于频控计数与日志关联）
     */
    private String sourceIpHash;
    /**
     * 设备种子哈希（可空）
     */
    private String deviceHash;
    /**
     * 命中策略：IP_RATE / SUBJECT_RATE / daily_limit / total_limit / UNIQUE_REJECT / TOO_FAST / ACCESS_DENIED
     */
    private String hitPolicy;
    /**
     * BLOCK 拦截 / PASS 放行
     */
    private String action;
    /**
     * 请求摘要（不落答案内容/业务 id 明文）
     */
    private String requestSummary;
    /**
     * 作答耗时（秒，参考；提交类请求命中时记录，可空）
     */
    private Integer durationSeconds;
    /**
     * 命中时间（请求发生时间）
     */
    private Date createTime;
}
