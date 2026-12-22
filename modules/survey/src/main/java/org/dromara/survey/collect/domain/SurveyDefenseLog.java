package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * survey_defense_log 实体（由 DDL 生成）
 */
@Data
@TableName("survey_defense_log")
public class SurveyDefenseLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 问卷 id */
    @TableField("survey_id")
    private Long surveyId;
    /** 版本 id（可空） */
    @TableField("version_id")
    private Long versionId;
    /** 入口码（可空） */
    @TableField("link_no")
    private String linkNo;
    /** 来源 IP 哈希（HMAC-SHA256 加盐，不存明文；仅用于频控计数与日志关联） */
    @TableField("source_ip_hash")
    private String sourceIpHash;
    /** 设备种子哈希（可空） */
    @TableField("device_hash")
    private String deviceHash;
    /** 命中策略：IP_RATE / SUBJECT_RATE / daily_limit / total_limit / UNIQUE_REJECT / TOO_FAST / ACCESS_DENIED */
    @TableField("hit_policy")
    private String hitPolicy;
    /** BLOCK 拦截 / PASS 放行 */
    private String action;
    /** 请求摘要（不落答案内容/业务 id 明文） */
    @TableField("request_summary")
    private String requestSummary;
    /** 作答耗时（秒，参考；提交类请求命中时记录，可空） */
    @TableField("duration_seconds")
    private Integer durationSeconds;
    /** 命中时间（请求发生时间） */
    @TableField("create_time")
    private Date createTime;
}
