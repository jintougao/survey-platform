package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.service.dto.SurveyContactGroupDto;

import java.util.List;

/**
 * 联系人组 服务
 */
public interface ISurveyContactGroupService {

    /** 分页 */
    Page<SurveyContactGroupDto> page(SurveyContactGroupDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyContactGroupDto get(Long id);
    /** 新增 */
    Long save(SurveyContactGroupDto dto);

    /** 修改 */
    void update(SurveyContactGroupDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
