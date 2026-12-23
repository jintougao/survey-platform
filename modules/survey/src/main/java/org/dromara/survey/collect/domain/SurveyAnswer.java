package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 答卷头表 survey_answer
 */
@Data
@TableName("survey_answer")
public class SurveyAnswer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 问卷ID */
    private Long surveyId;
    /** 版本ID */
    private Long versionId;
    /** 版本号冗余 */
    private Integer versionNo;
    /** 作答人用户ID（匿名模式为空） */
    private Long userId;
    /** 作答人姓名（匿名模式为空） */
    private String userName;
    /** 作答人部门ID（匿名模式强制为空） */
    private Long deptId;
    /** 作答人部门名称（匿名模式强制为空） */
    private String deptName;
    /** 就诊科室ID（患者答卷的就诊科室；非作答人所属部门dept_id） */
    private Long visitDeptId;
    /** 就诊科室名称（冗余快照） */
    private String visitDeptName;
    /** 就诊类型：1门诊 2急诊 3住院 4体检 5其他（字典survey_visit_type） */
    private Integer visitType;
    /** 匿名键：GLOBAL=HMAC(salt,userId)；PER_SURVEY=HMAC(salt,surveyId:userId) */
    private String anonKey;
    /** 业务标识值(就诊号/工号等)，展示与导出脱敏、不入日志；类型取所属版本survey_version.biz_key_type */
    private String bizKey;
    /** 流水号，同一业务标识下区分多次就诊/多份 */
    private String bizSerial;
    /** 调查批次号，limit_scope=4 唯一维度 */
    private String batchNo;
    /** 提交修订号：默认1；可覆盖提交原地修订+1，以最后一次为准 */
    private Integer revision;
    /** 1正常 2作废 */
    private Integer status;
    /** 提交时间 */
    private Date submitTime;
    /** 作答耗时（秒，参考） */
    private Integer durationSeconds;
    /** 评分题数量（本答卷作答的评分题数，提交时快照） */
    private Integer ratingCount;
    /** 用户得分（各评分题得分合计，提交时快照；无评分题为空） */
    private BigDecimal userScore;
    /** 评分题总分（各评分题满分合计，提交时快照；无评分题为空） */
    private BigDecimal fullScore;
    /** 得分率（0-100：user_score/full_score*100，保留2位；无评分题或满分为0为空） */
    private BigDecimal scoreRate;
    /** 作答人满意度（0-100，提交时快照：默认取评分题得分率score_rate，配置满意度指标口径时按口径计算；无评分题/无口径为空） */
    private BigDecimal satisfactionScore;
    /** 后端逻辑路径重算快照:{reachedNos,skippedNos,hiddenNos};供分支分析/统计下钻;前端answerPath仅参考不落库 */
    private String logicPathJson;
    /** 客户端IP（仅安全审计/频控；页面/导出脱敏） */
    private String clientIp;
    /** 创建时间 */
    private Date createTime;
    /** 启用状态：0正常 9删除 */
    private Integer enable;
    /** 投放任务（无投放上下文为空） */
    private Long deliveryId;
    /** 回收渠道：H5_QR/H5_LINK/EMBED/SYSTEM_EMBED/WECHAT_MP/SMS/WECOM/OA_TODO... */
    private String channelCode;
    /** 提交时的匿名档快照 */
    private Integer anonymityLevel;
    /** 1匿名池 2实名池 */
    private Integer pool;
    /** 1有效 0无效 */
    private Integer validFlag;
    /** TOO_FAST / REQUIRED_MISSING */
    private String invalidReason;
    /** 设备种子哈希（仅去重/频控，不存明文） */
    private String deviceHash;
    /** 0未处理 1已标记处理 */
    private Integer processFlag;
    /** 处理人ID */
    private Long processorId;
    /** 处理时间 */
    private Date processTime;
    /** 提交时语言枚举:0简体中文 1繁体中文 2英文 3韩文 4日文(仅分析用,不影响答案存储;缺省/非法值按服务端解析的currentLang->default_lang兜底) */
    private Integer submitLang;
    /** 唯一键（limit_scope 维度 + 主体；one_response=0 时为空） */
    private String uniqueKey;
}
