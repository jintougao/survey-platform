package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_channel_bind 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_channel_bind")
public class SurveyChannelBind extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 渠道编码（WECHAT_MP/SMS/WECOM/ALIPAY/H5/EMBED...） */
    @TableField("channel_code")
    private String channelCode;
    /** 承载问卷 id */
    @TableField("survey_id")
    private Long surveyId;
    /** 承载版本 id（替换问卷/版本即更新指针） */
    @TableField("version_id")
    private Long versionId;
    /** 承载形式（模板消息跳转 H5/短链/待办卡片/生活号/嵌入...） */
    @TableField("carry_form")
    private String carryForm;
    /** 嵌入/对接配置 JSON（iframe/超链接/JS/容器高度/IP 白名单/固定嵌入地址） */
    @TableField("embed_config")
    private String embedConfig;
    /** 0 启用 1 停用 */
    private Integer status;
    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;
}
