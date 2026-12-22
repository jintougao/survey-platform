package org.dromara.survey.collect.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.collect.controller.web.vo.SurveyChannelBindVo;
import org.dromara.survey.collect.service.ISurveyDeliveryService;
import org.dromara.survey.collect.service.dto.SurveyChannelBindDto;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 触达渠道接入状态与承载配置
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/channel")
public class SurveyChannelController extends BaseController {

    private final ISurveyDeliveryService deliveryService;

    /**
     * 渠道承载配置分页
     */
    @SaCheckPermission("survey:channel:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyChannelBindVo> page(SurveyChannelBindVo reqVo, PageQuery pageQuery) {
        Page<SurveyChannelBindDto> page = deliveryService.channelPage(VoConverter.toDto(reqVo, SurveyChannelBindDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyChannelBindVo.class)));
    }
}
