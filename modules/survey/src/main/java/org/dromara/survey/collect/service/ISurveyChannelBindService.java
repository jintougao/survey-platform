package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.service.dto.SurveyChannelBindDto;

import java.util.List;

/**
 * 渠道承载配置 服务
 */
public interface ISurveyChannelBindService {

    /** 分页 */
    Page<SurveyChannelBindDto> page(SurveyChannelBindDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyChannelBindDto get(Long id);
    /** 新增 */
    Long save(SurveyChannelBindDto dto);

    /** 修改 */
    void update(SurveyChannelBindDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
