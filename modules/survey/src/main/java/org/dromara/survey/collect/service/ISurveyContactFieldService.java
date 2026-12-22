package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.service.dto.SurveyContactFieldDto;

import java.util.List;

/**
 * 联系人自定义字段 服务
 */
public interface ISurveyContactFieldService {

    /** 分页 */
    Page<SurveyContactFieldDto> page(SurveyContactFieldDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyContactFieldDto get(Long id);
    /** 新增 */
    Long save(SurveyContactFieldDto dto);

    /** 修改 */
    void update(SurveyContactFieldDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
