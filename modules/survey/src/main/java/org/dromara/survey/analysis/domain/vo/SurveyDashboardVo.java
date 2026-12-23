package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.dto.SurveyDashboardDto;

/**
 * SurveyDashboard VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDashboardDto.class)
public class SurveyDashboardVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 看板名称
     */
    private String boardName;
    /**
     * 0 禁用 1 启用 9 删除（新建默认禁用）
     */
    private Integer status;
    /**
     * 可见角色（JSON）：dept_contact/dept_leader/hospital_admin/external
     */
    private String visibleRoles;
    /**
     * 0 未开启 1 免登录链接 2 口令访问
     */
    private Integer shareMode;
    /**
     * 访问口令哈希（share_mode=2）
     */
    private String sharePasswordHash;
    /**
     * 分享令牌（重新生成即替换）
     */
    private String shareToken;
    /**
     * 链接有效期（7/30/90 天）
     */
    private Date shareExpireTime;
    /**
     * 1 只读完整看板 2 仅汇总指标卡
     */
    private Integer shareScope;
    /**
     * 是否允许外部人员访问
     */
    private Integer externalEnabled;
}
