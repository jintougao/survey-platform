package org.dromara.survey.analysis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.analysis.domain.SurveyAiAnalysis;
import org.dromara.survey.analysis.mapper.SurveyAiAnalysisMapper;
import org.dromara.survey.analysis.service.ISurveyAnalysisService;
import org.dromara.survey.analysis.domain.dto.DeptCompareDto;
import org.dromara.survey.analysis.domain.dto.MultiDimOverviewDto;
import org.dromara.survey.analysis.domain.dto.MultiDimQueryDto;
import org.dromara.survey.analysis.domain.dto.SurveyAiAnalysisDto;
import org.dromara.survey.analysis.domain.dto.SurveyTrendDto;
import org.dromara.survey.collect.domain.SurveyAnswer;
import org.dromara.survey.collect.domain.SurveyAnswerDetail;
import org.dromara.survey.collect.mapper.SurveyAnswerDetailMapper;
import org.dromara.survey.collect.mapper.SurveyAnswerMapper;
import org.dromara.survey.operation.domain.SurveyTicket;
import org.dromara.survey.operation.mapper.SurveyTicketMapper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据分析服务实现（统计口径基于 survey_answer；多维/交叉/文本分析）
 */
@Service
@RequiredArgsConstructor
public class SurveyAnalysisServiceImpl implements ISurveyAnalysisService {

    private final SurveyAnswerMapper answerMapper;
    private final SurveyAnswerDetailMapper detailMapper;
    private final SurveyTicketMapper ticketMapper;
    private final SurveyAiAnalysisMapper aiAnalysisMapper;
    private final QuestionMapper questionMapper;
    private final SurveyVersionQuestionMapper relationMapper;

    /**
     * 查询多维分析总览（仅统计有效答卷）
     */
    @Override
    public MultiDimOverviewDto overview(MultiDimQueryDto query) {
        List<SurveyAnswer> answers = queryAnswers(query);
        // 总回收量与有效答卷数（validFlag=1）
        long total = answers.size();
        long valid = answers.stream().filter(a -> Integer.valueOf(1).equals(a.getValidFlag())).count();
        MultiDimOverviewDto dto = new MultiDimOverviewDto();
        dto.setTotalCount(total);
        dto.setValidCount(valid);
        // 有效率 = 有效数 / 总数 × 100，无样本时返回 null
        dto.setValidRate(total == 0 ? null : BigDecimal.valueOf(valid).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP));
        dto.setAvgSatisfaction(avgSatisfaction(answers));
        // 作答时长均值：仅统计 durationSeconds 有值的答卷
        long durationSum = 0;
        int durationCount = 0;
        for (SurveyAnswer a : answers) {
            if (a.getDurationSeconds() != null) {
                durationSum += a.getDurationSeconds();
                durationCount++;
            }
        }
        dto.setAvgDurationSeconds(durationCount == 0 ? null
            : BigDecimal.valueOf(durationSum).divide(BigDecimal.valueOf(durationCount), 2, RoundingMode.HALF_UP));
        // 待处理工单：排除已完成(4)与已关闭(9)状态，按工单数据权限过滤
        dto.setPendingTicketCount(ticketMapper.selectCountDataScope(Wrappers.<SurveyTicket>lambdaQuery()
            .notIn(SurveyTicket::getStatus, List.of(4, 9))));
        // 覆盖问卷数：按 surveyId 去重
        dto.setSurveyCount(answers.stream().map(SurveyAnswer::getSurveyId).distinct().count());
        return dto;
    }

    /**
     * 查询按月的满意度趋势
     */
    @Override
    public List<SurveyTrendDto> trend(MultiDimQueryDto query) {
        List<SurveyAnswer> answers = queryAnswers(query);
        // 按提交月份分组（提交时间为空的答卷不参与趋势）
        Map<String, List<SurveyAnswer>> byMonth = new LinkedHashMap<>();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM");
        for (SurveyAnswer a : answers) {
            if (a.getSubmitTime() == null) {
                continue;
            }
            byMonth.computeIfAbsent(fmt.format(a.getSubmitTime()), k -> new ArrayList<>()).add(a);
        }
        List<String> months = new ArrayList<>(byMonth.keySet());
        months.sort(Comparator.naturalOrder());
        List<SurveyTrendDto> result = new ArrayList<>();
        // 月份升序输出，逐月汇总回收量、有效量与满意度均值
        for (String month : months) {
            List<SurveyAnswer> group = byMonth.get(month);
            SurveyTrendDto dto = new SurveyTrendDto();
            dto.setPeriod(month);
            dto.setCount((long) group.size());
            dto.setValidCount(group.stream().filter(a -> Integer.valueOf(1).equals(a.getValidFlag())).count());
            dto.setAvgSatisfaction(avgSatisfaction(group));
            result.add(dto);
        }
        return result;
    }

    /**
     * 查询科室满意度对比
     */
    @Override
    public List<DeptCompareDto> deptCompare(MultiDimQueryDto query) {
        List<SurveyAnswer> answers = queryAnswers(query);
        BigDecimal hospitalAvg = avgSatisfaction(answers);
        // 按就诊科室分组，缺失时回退到答卷科室；键前缀避免两类科室ID冲突
        Map<String, List<SurveyAnswer>> byDept = new LinkedHashMap<>();
        Map<String, Long> deptIds = new LinkedHashMap<>();
        for (SurveyAnswer a : answers) {
            String key = a.getVisitDeptId() == null ? ("D" + a.getDeptId()) : ("V" + a.getVisitDeptId());
            byDept.computeIfAbsent(key, k -> new ArrayList<>()).add(a);
            deptIds.put(key, a.getVisitDeptId() != null ? a.getVisitDeptId() : a.getDeptId());
        }
        List<DeptCompareDto> result = new ArrayList<>();
        // 逐科室计算满意度均值及与全院均值的差值
        for (Map.Entry<String, List<SurveyAnswer>> entry : byDept.entrySet()) {
            List<SurveyAnswer> group = entry.getValue();
            SurveyAnswer first = group.get(0);
            DeptCompareDto dto = new DeptCompareDto();
            dto.setDeptId(deptIds.get(entry.getKey()));
            dto.setDeptName(first.getVisitDeptName() != null ? first.getVisitDeptName() : first.getDeptName());
            dto.setCount((long) group.size());
            dto.setAvgSatisfaction(avgSatisfaction(group));
            // 与全院均值的差值（正值为高于全院）
            if (dto.getAvgSatisfaction() != null && hospitalAvg != null) {
                dto.setDiffFromHospital(dto.getAvgSatisfaction().subtract(hospitalAvg));
            }
            result.add(dto);
        }
        // 按满意度均值降序，空值排末位
        result.sort((a, b) -> {
            if (a.getAvgSatisfaction() == null && b.getAvgSatisfaction() == null) {
                return 0;
            }
            if (a.getAvgSatisfaction() == null) {
                return 1;
            }
            if (b.getAvgSatisfaction() == null) {
                return -1;
            }
            return b.getAvgSatisfaction().compareTo(a.getAvgSatisfaction());
        });
        // 依次填充排名（从1开始）
        for (int i = 0; i < result.size(); i++) {
            result.get(i).setRank(i + 1);
        }
        return result;
    }

    /** 交叉分析：维度 × 指标（默认满意度均值 + 回收量） */
    @Override
    public Map<String, Object> cross(MultiDimQueryDto query) {
        List<SurveyAnswer> answers = queryAnswers(query);
        Map<String, List<SurveyAnswer>> groups = new LinkedHashMap<>();
        // 维度默认按就诊类型，支持按科室分组
        String dimension = query == null || query.getDimension() == null ? "visitType" : query.getDimension();
        if ("dept".equalsIgnoreCase(dimension)) {
            // 科室维度：按就诊科室名称分组，缺失归为“未知科室”
            for (SurveyAnswer a : answers) {
                String key = a.getVisitDeptName() == null ? "未知科室" : a.getVisitDeptName();
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(a);
            }
        } else {
            // 就诊类型维度：编码映射中文标签，未识别归为“其他”
            Map<String, String> labels = Map.of("1", "门诊", "2", "急诊", "3", "住院", "4", "体检", "5", "其他");
            for (SurveyAnswer a : answers) {
                String key = a.getVisitType() == null ? "未知" : labels.getOrDefault(String.valueOf(a.getVisitType()), "其他");
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(a);
            }
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        // 逐组汇总回收量、有效量与满意度均值
        for (Map.Entry<String, List<SurveyAnswer>> entry : groups.entrySet()) {
            List<SurveyAnswer> group = entry.getValue();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("dimensionKey", entry.getKey());
            row.put("count", group.size());
            row.put("validCount", group.stream().filter(a -> Integer.valueOf(1).equals(a.getValidFlag())).count());
            row.put("avgSatisfaction", avgSatisfaction(group));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dimension", dimension);
        result.put("rows", rows);
        return result;
    }

    /** 开放题文本分析（关键词归因；未接大模型时落示例分析结果） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long analyzeText(Long surveyId, Integer periodType, String period) {
        // 仅取有效答卷（未删除、已提交、有效标记）
        List<SurveyAnswer> answers = answerMapper.selectList(Wrappers.<SurveyAnswer>lambdaQuery()
            .eq(surveyId != null, SurveyAnswer::getSurveyId, surveyId)
            .eq(SurveyAnswer::getEnable, 0)
            .eq(SurveyAnswer::getStatus, 1)
            .eq(SurveyAnswer::getValidFlag, 1));
        List<String> texts = new ArrayList<>();
        if (!answers.isEmpty()) {
            // 批量加载有效答卷的作答明细（含文本答案）
            List<Long> answerIds = answers.stream().map(SurveyAnswer::getId).toList();
            List<SurveyAnswerDetail> details = detailMapper.selectList(Wrappers.<SurveyAnswerDetail>lambdaQuery()
                .in(SurveyAnswerDetail::getAnswerId, answerIds)
                .isNotNull(SurveyAnswerDetail::getAnswerText));
            // 通过版本题目关系定位题目，仅提取开放题（题型3）文本
            Map<Long, Question> questionMap = new LinkedHashMap<>();
            for (SurveyAnswerDetail d : details) {
                if (d.getAnswerText() == null || d.getAnswerText().isBlank()) {
                    continue;
                }
                SurveyVersionQuestion relation = relationMapper.selectById(d.getQuestionId());
                if (relation == null) {
                    continue;
                }
                // 按原题ID缓存题目定义，避免重复查询
                Question q = questionMap.computeIfAbsent(relation.getQuestionId(), questionMapper::selectById);
                if (q != null && Integer.valueOf(3).equals(q.getQuestionType())) {
                    texts.add(d.getAnswerText());
                }
            }
        }
        // 主题关键词词典：按主题命中对开放题文本归因
        Map<String, List<String>> topicKeywords = new LinkedHashMap<>();
        topicKeywords.put("等候时间", List.of("等待", "排队", "等了", "等候", "太慢", "很快"));
        topicKeywords.put("服务态度", List.of("态度", "热情", "耐心", "冷淡", "不耐烦", "负责"));
        topicKeywords.put("就医环境", List.of("环境", "卫生", "干净", "停车", "拥挤"));
        topicKeywords.put("费用与流程", List.of("收费", "费用", "流程", "手续", "报销", "医保"));
        Map<String, List<String>> opinions = new LinkedHashMap<>();
        // 逐主题扫描文本：命中关键词则收集示例（截断100字），含负面词时计入负向提及
        for (Map.Entry<String, List<String>> entry : topicKeywords.entrySet()) {
            List<String> hits = new ArrayList<>();
            int negative = 0;
            for (String text : texts) {
                for (String kw : entry.getValue()) {
                    if (text.contains(kw)) {
                        hits.add(text.length() > 100 ? text.substring(0, 100) : text);
                        if (text.contains("慢") || text.contains("差") || text.contains("冷淡") || text.contains("不耐烦")
                            || text.contains("拥挤") || text.contains("贵")) {
                            negative++;
                        }
                        break;
                    }
                }
            }
            // 每主题最多保留5条示例
            if (!hits.isEmpty()) {
                opinions.put(entry.getKey(), hits.size() > 5 ? hits.subList(0, 5) : hits);
            }
        }
        int positive = 0;
        int negative = 0;
        // 整体情感判定：负面词优先，其次正面词，其余归为中性
        for (String text : texts) {
            boolean neg = text.contains("不满意") || text.contains("差") || text.contains("慢") || text.contains("差评")
                || text.contains("投诉") || text.contains("冷淡");
            boolean pos = text.contains("满意") || text.contains("好") || text.contains("感谢") || text.contains("赞");
            if (neg) {
                negative++;
            } else if (pos) {
                positive++;
            }
        }
        // 组装分析结果 JSON：样本数、情感分布与主题明细
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode root = mapper.createObjectNode();
        root.put("totalTexts", texts.size());
        ObjectNode sentiment = root.putObject("sentiment");
        sentiment.put("positive", positive);
        sentiment.put("negative", negative);
        sentiment.put("neutral", Math.max(0, texts.size() - positive - negative));
        ArrayNode topics = root.putArray("topics");
        for (Map.Entry<String, List<String>> entry : opinions.entrySet()) {
            ObjectNode topic = topics.addObject();
            topic.put("topic", entry.getKey());
            topic.put("hitCount", entry.getValue().size());
            ArrayNode examples = topic.putArray("examples");
            entry.getValue().forEach(examples::add);
            topic.put("priority", entry.getKey().equals("服务态度") || entry.getKey().equals("等候时间") ? "高" : "中");
        }
        // 落库保存分析结果，模型名标记为关键词分析器
        SurveyAiAnalysis entity = new SurveyAiAnalysis();
        entity.setSurveyId(surveyId);
        entity.setPeriodType(periodType);
        entity.setPeriod(period);
        entity.setStatus(1);
        entity.setSampleFlag(1);
        entity.setModelName("keyword-analyzer");
        entity.setResultJson(root.toString());
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        entity.setCreator(userId);
        entity.setUpdater(userId);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        aiAnalysisMapper.insert(entity);
        return entity.getId();
    }

    /**
     * 查询文本分析结果（id 为空时取最新一条）
     */
    @Override
    public SurveyAiAnalysisDto textResult(Long id) {
        // id 为空时取最新一条分析记录
        SurveyAiAnalysis entity = id == null ? aiAnalysisMapper.selectOne(Wrappers.<SurveyAiAnalysis>lambdaQuery()
            .orderByDesc(SurveyAiAnalysis::getId).last("limit 1")) : aiAnalysisMapper.selectById(id);
        if (entity == null) {
            throw new ServiceException("分析结果不存在");
        }
        return MapstructUtils.convert(entity, SurveyAiAnalysisDto.class);
    }

    /**
     * 按多维查询条件检索有效答卷列表
     */
    private List<SurveyAnswer> queryAnswers(MultiDimQueryDto query) {
        return answerMapper.selectList(buildQueryWrapper(query));
    }

    /**
     * 构建多维分析答题查询条件（统计口径 §3.7.5：仅有效答卷）
     */
    private LambdaQueryWrapper<SurveyAnswer> buildQueryWrapper(MultiDimQueryDto query) {
        LambdaQueryWrapper<SurveyAnswer> lqw = Wrappers.lambdaQuery();
        // 统一统计口径：未删除、已提交、有效答卷
        lqw.eq(SurveyAnswer::getEnable, 0)
            .eq(SurveyAnswer::getStatus, 1)
            .eq(SurveyAnswer::getValidFlag, 1);
        if (query != null) {
            // 动态拼接问卷、就诊类型、科室与提交时间范围条件
            lqw.eq(query.getSurveyId() != null, SurveyAnswer::getSurveyId, query.getSurveyId());
            lqw.in(query.getSurveyIds() != null && !query.getSurveyIds().isEmpty(),
                SurveyAnswer::getSurveyId, query.getSurveyIds());
            lqw.eq(query.getVisitType() != null, SurveyAnswer::getVisitType, query.getVisitType());
            if (query.getDeptId() != null) {
                // 科室条件同时匹配就诊科室与答卷科室
                lqw.and(w -> w.eq(SurveyAnswer::getVisitDeptId, query.getDeptId())
                    .or().eq(SurveyAnswer::getDeptId, query.getDeptId()));
            }
            lqw.ge(query.getStartTime() != null, SurveyAnswer::getSubmitTime, query.getStartTime());
            lqw.le(query.getEndTime() != null, SurveyAnswer::getSubmitTime, query.getEndTime());
        }
        return lqw;
    }

    /**
     * 计算答卷满意度均值
     */
    private BigDecimal avgSatisfaction(List<SurveyAnswer> answers) {
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        // 忽略未打分的答卷记录
        for (SurveyAnswer a : answers) {
            if (a.getSatisfactionScore() != null) {
                sum = sum.add(a.getSatisfactionScore());
                count++;
            }
        }
        return count == 0 ? null : sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}
