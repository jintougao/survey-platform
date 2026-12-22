package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class EmployeeImportResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Integer total;
    private Integer inserted;
    private Integer updated;
    private Integer skipped;
}
