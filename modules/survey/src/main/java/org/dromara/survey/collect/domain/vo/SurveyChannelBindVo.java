package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.dto.SurveyChannelBindDto;

/**
 * SurveyChannelBind VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyChannelBindDto.class)
public class SurveyChannelBindVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 渠道编码（WECHAT_MP/SMS/WECOM/ALIPAY/H5/EMBED...）
     */
    private String channelCode;
    /**
     * 承载问卷 id
     */
    private Long surveyId;
    /**
     * 承载版本 id（替换问卷/版本即更新指针）
     */
    private Long versionId;
    /**
     * 承载形式（模板消息跳转 H5/短链/待办卡片/生活号/嵌入...）
     */
    private String carryForm;
    /**
     * 嵌入/对接配置 JSON（iframe/超链接/JS/容器高度/IP 白名单/固定嵌入地址）
     */
    private String embedConfig;
    /**
     * 0 启用 1 停用
     */
    private Integer status;
    /**
     * 排序
     */
    private Integer sortOrder;
}
