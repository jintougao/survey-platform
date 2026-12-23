package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class EmployeeImportResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 导入总记录数
     */
    private Integer total;
    /**
     * 新增记录数
     */
    private Integer inserted;
    /**
     * 更新记录数
     */
    private Integer updated;
    /**
     * 跳过记录数
     */
    private Integer skipped;
}
