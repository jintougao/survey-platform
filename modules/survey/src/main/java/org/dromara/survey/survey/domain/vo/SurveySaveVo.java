package org.dromara.survey.survey.domain.vo;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 新建/修改问卷入参 VO（前端参数仅通过 VO 传递，Controller 转 DTO 后调用 Service）
 */
@Data
@AutoMapper(target = SurveySaveDto.class, reverseConvertGenerate = false)
public class SurveySaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 问卷ID（修改时必填）
     */
    private Long id;

    /**
     * 问卷标题
     */
    @NotBlank(message = "问卷标题不能为空")
    @Size(max = 200, message = "问卷标题长度不能超过{max}个字符")
    private String title;

    /**
     * 封面图URL
     */
    @Size(max = 500, message = "封面图URL长度不能超过{max}个字符")
    private String coverImage;

    /**
     * 归属机构ID
     */
    private Long deptId;

    /**
     * 归属机构名称
     */
    @Size(max = 200, message = "归属机构名称长度不能超过{max}个字符")
    private String deptName;

    /**
     * 必须审批：1是 0否
     */
    private Integer approvalRequired;

    /**
     * 审批流JSON
     */
    private JsonNode approvalFlow;

    /**
     * 排序号
     */
    private Integer sortOrder;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注长度不能超过{max}个字符")
    private String remarks;

    /**
     * 问卷类型：1门诊 2住院 3职工 4职能部门 5医技部门 6其他
     */
    private Integer surveyType;

    /**
     * 可见范围：1全院通用 2科室自建
     */
    private Integer belongScope;

    // ---------- 新建问卷时 V1 草稿默认设置 ----------

    /**
     * 版本备注名（为空时默认生成「系统自动创建版本V{版本号}」）
     */
    @Size(max = 200, message = "版本备注名长度不能超过{max}个字符")
    private String versionName;

    /**
     * 问卷说明（富文本）
     */
    private String description;

    /**
     * 匿名作答：1匿名 0实名
     */
    private Integer anonymous;

    /**
     * 一人一次：1是 0否
     */
    private Integer oneResponse;

    /**
     * 限制范围：1整问卷 2按版本 3按就诊批次 4按调查批次
     */
    private Integer limitScope;

    /**
     * 答卷模式：1单次提交 2可覆盖
     */
    private Integer answerMode;

    /**
     * 业务标识类型：0无 1门诊号 2住院号 3工号 4自定义
     */
    private Integer bizKeyType;

    /**
     * 默认语言枚举码：0简体中文 1繁体中文 2英文 3韩文 4日文
     */
    private Integer defaultLang;

    /**
     * 支持语言枚举码集合
     */
    private List<Integer> supportLangs;

    /**
     * 采集窗口开始时间
     */
    private Date startTime;

    /**
     * 采集窗口结束时间
     */
    private Date endTime;

    // ---------- 新建问卷时可选：选择模板 / 批量初始题目 ----------

    /**
     * 选择模板创建时传：模板版本ID（启用模板的启用版本）
     */
    private Long templateVersionId;

    /**
     * 批量新增初始题目（仅新建时生效；结构同单题保存）
     */
    private List<QuestionSaveVo> questions;
}
