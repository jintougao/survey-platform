package org.dromara.survey.collect.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.collect.domain.SurveyLink;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 投放链接 DTO
 */
@Data
@AutoMapper(target = SurveyLink.class)
public class SurveyLinkDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 主键ID */
    private Long id;
    /** 入口码/问卷编号（落地页 /app/survey/entry/{linkNo}） */
    private String linkNo;
    /** 指向的问卷 id */
    private Long surveyId;
    /** 指向的版本 id（系统对接"替换为当前问卷"只更新此指针） */
    private Long versionId;
    /** 所属投放任务（可空=版本级通用入口） */
    private Long deliveryId;
    /** 1 移动端 2 电脑端 3 嵌入 4 系统对接 5 匿名签名短链 */
    private Integer linkType;
    /** 访问令牌（随机） */
    private String token;
    /** HMAC 签名（短链/校验） */
    private String sign;
    /** 有效期 */
    private Date expireTime;
    /** JSON：{ipWhitelist:[], password?:null, referer?:...} */
    private String accessControl;
    /** 来源渠道（回收分布用；可空） */
    private String channelCode;
    /** 链接指定语言枚举（可空=版本默认语言/用户偏好）:0简体中文 1繁体中文 2英文 3韩文 4日文 */
    private Integer lang;
    /** 0 有效 1 失效 9 删除 */
    private Integer status;
    /** 创建人ID */
    private Long creator;
    /** 创建时间 */
    private Date createTime;
    /** 更新人ID */
    private Long updater;
    /** 更新时间 */
    private Date updateTime;
}
