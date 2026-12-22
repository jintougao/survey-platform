package org.dromara.survey.survey.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.survey.service.dto.ApprovalFlowDto;

import java.util.List;

/**
 * 审批流程设置服务
 */
public interface ISurveyApprovalFlowService {

    Page<ApprovalFlowDto> page(ApprovalFlowDto query, PageQuery pageQuery);

    void create(ApprovalFlowDto dto);

    void update(ApprovalFlowDto dto);

    void delete(List<Long> ids);
}
