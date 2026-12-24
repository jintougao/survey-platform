package org.dromara.survey.operation.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.survey.operation.domain.SurveyTicket;
import org.dromara.survey.operation.domain.dto.SurveyTicketDto;

import java.util.List;

/**
 * survey_ticket Mapper
 * <p>数据权限按责任科室（resp_dept_id）与创建人/处理人（creator/processor_id）控制；内部去重、编号生成等需全局可见的查询使用未标注的基础方法或 DataPermissionHelper.ignore。</p>
 */
public interface SurveyTicketMapper extends BaseMapperPlus<SurveyTicket, SurveyTicketDto> {

    /**
     * 分页查询工单（带数据权限：责任科室/创建人或处理人）
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "resp_dept_id"),
        @DataColumn(key = "userName", value = "creator"),
        @DataColumn(key = "userName", value = "processor_id")
    })
    default Page<SurveyTicket> selectPageDataScope(@Param("page") Page<SurveyTicket> page,
                                                   @Param(Constants.WRAPPER) Wrapper<SurveyTicket> queryWrapper) {
        return this.selectPage(page, queryWrapper);
    }

    /**
     * 查询工单列表（带数据权限：责任科室/创建人或处理人）
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "resp_dept_id"),
        @DataColumn(key = "userName", value = "creator"),
        @DataColumn(key = "userName", value = "processor_id")
    })
    default List<SurveyTicket> selectListDataScope(@Param(Constants.WRAPPER) Wrapper<SurveyTicket> queryWrapper) {
        return this.selectList(queryWrapper);
    }

    /**
     * 按主键查询工单（带数据权限：责任科室/创建人或处理人）
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "resp_dept_id"),
        @DataColumn(key = "userName", value = "creator"),
        @DataColumn(key = "userName", value = "processor_id")
    })
    default SurveyTicket selectByIdDataScope(Long id) {
        return this.selectById(id);
    }

    /**
     * 统计工单数量（带数据权限：责任科室/创建人或处理人）
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "resp_dept_id"),
        @DataColumn(key = "userName", value = "creator"),
        @DataColumn(key = "userName", value = "processor_id")
    })
    default Long selectCountDataScope(@Param(Constants.WRAPPER) Wrapper<SurveyTicket> queryWrapper) {
        return this.selectCount(queryWrapper);
    }
}
