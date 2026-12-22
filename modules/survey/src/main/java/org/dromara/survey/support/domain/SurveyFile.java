package org.dromara.survey.support.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * survey_file 实体（由 DDL 生成）
 */
@Data
@TableName("survey_file")
public class SurveyFile implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID（对外即fileId） */
    @TableId("id")
    private Long id;
    /** 问卷ID */
    @TableField("survey_id")
    private Long surveyId;
    /** 版本ID */
    @TableField("version_id")
    private Long versionId;
    /** 版本题目ID（survey_version_question.id；文件上传题） */
    @TableField("question_id")
    private Long questionId;
    /** 绑定答卷ID（空=临时文件） */
    @TableField("answer_id")
    private Long answerId;
    /** 原始文件名（去除路径分隔符） */
    @TableField("file_name")
    private String fileName;
    /** 文件大小（字节） */
    @TableField("file_size")
    private Long fileSize;
    /** 小写扩展名 */
    private String ext;
    /** 内容类型 */
    @TableField("mime_type")
    private String mimeType;
    /** 对象存储Key(私有桶),不存公网URL */
    @TableField("object_key")
    private String objectKey;
    /** 内容摘要SHA-256（完整性/去重参考） */
    private String sha256;
    /** 实名上传人ID（匿名模式为空） */
    @TableField("uploader_id")
    private Long uploaderId;
    /** 匿名上传者键（匿名模式） */
    @TableField("uploader_anon_key")
    private String uploaderAnonKey;
    /** 0临时 1已绑定 9已删除 */
    private Integer status;
    /** 上传时间 */
    @TableField("create_time")
    private Date createTime;
    /** 绑定/状态变更时间 */
    @TableField("update_time")
    private Date updateTime;
    /** 1题目附件 2工单附件 3表扬附件 4报告PDF 5导入文件 6外观素材 */
    @TableField("biz_type")
    private Integer bizType;
    /** 关联业务主键（工单ID/表扬ID/报告ID/批次ID等） */
    @TableField("biz_id")
    private Long bizId;
}
