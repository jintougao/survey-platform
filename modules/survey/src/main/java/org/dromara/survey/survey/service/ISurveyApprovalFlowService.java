package org.dromara.survey.survey.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.survey.domain.dto.ApprovalFlowDto;

import java.util.List;

/**
 * 审批流程设置服务
 */
public interface ISurveyApprovalFlowService {

    /**
     * 分页查询审批流程设置
     */
    Page<ApprovalFlowDto> page(ApprovalFlowDto query, PageQuery pageQuery);

    /**
     * 新建审批流程设置
     */
    void create(ApprovalFlowDto dto);

    /**
     * 修改审批流程设置
     */
    void update(ApprovalFlowDto dto);

    /**
     * 删除审批流程设置
     */
    void delete(List<Long> ids);
}
