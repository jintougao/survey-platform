package org.dromara.survey.survey.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.survey.survey.domain.SurveyApproval;
import org.dromara.survey.survey.domain.dto.ApprovalDto;

import java.util.List;

/**
 * 问卷审批实例 Mapper
 * <p>数据权限按提交人所属科室（org_id）与提交人（submitter_id）控制；内部校验/统计等需全局可见的查询使用未标注的基础方法或 DataPermissionHelper.ignore。</p>
 */
public interface SurveyApprovalMapper extends BaseMapperPlus<SurveyApproval, ApprovalDto> {

    /**
     * 分页查询审批实例（带数据权限：按提交人科室/提交人过滤）
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "org_id"),
        @DataColumn(key = "userName", value = "submitter_id")
    })
    default Page<SurveyApproval> selectPageDataScope(@Param("page") Page<SurveyApproval> page,
                                                     @Param(Constants.WRAPPER) Wrapper<SurveyApproval> queryWrapper) {
        return this.selectPage(page, queryWrapper);
    }

    /**
     * 查询审批实例列表（带数据权限：按提交人科室/提交人过滤）
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "org_id"),
        @DataColumn(key = "userName", value = "submitter_id")
    })
    default List<SurveyApproval> selectListDataScope(@Param(Constants.WRAPPER) Wrapper<SurveyApproval> queryWrapper) {
        return this.selectList(queryWrapper);
    }

    /**
     * 统计审批实例数量（带数据权限：按提交人科室/提交人过滤）
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "org_id"),
        @DataColumn(key = "userName", value = "submitter_id")
    })
    default Long selectCountDataScope(@Param(Constants.WRAPPER) Wrapper<SurveyApproval> queryWrapper) {
        return this.selectCount(queryWrapper);
    }
}
