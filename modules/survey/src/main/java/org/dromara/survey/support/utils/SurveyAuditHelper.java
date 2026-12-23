package org.dromara.survey.support.utils;

import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.support.domain.SurveyBaseEntity;

import java.util.Date;

/**
 * 业务表审计字段赋值辅助（业务表无 create_dept / tenant_id，见附录 A.2）
 */
public final class SurveyAuditHelper {

    /**
     * 私有构造，工具类禁止实例化
     */
    private SurveyAuditHelper() {
    }

    /**
     * 新建时填充 creator/create_time/updater/update_time
     */
    public static void fillCreate(SurveyBaseEntity entity) {
        Long userId = LoginHelper.getUserId();
        Date now = new Date();
        entity.setCreator(userId);
        entity.setCreateTime(now);
        entity.setUpdater(userId);
        entity.setUpdateTime(now);
    }

    /**
     * 更新时填充 updater/update_time
     */
    public static void fillUpdate(SurveyBaseEntity entity) {
        entity.setUpdater(LoginHelper.getUserId());
        entity.setUpdateTime(new Date());
    }
}
