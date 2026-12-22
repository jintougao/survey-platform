package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.service.dto.SurveyContactDto;

import java.util.List;

/**
 * 联系人名单 服务
 */
public interface ISurveyContactService {

    /** 分页 */
    Page<SurveyContactDto> page(SurveyContactDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyContactDto get(Long id);
    /** 新增 */
    Long save(SurveyContactDto dto);

    /** 修改 */
    void update(SurveyContactDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
