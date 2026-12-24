package org.dromara.survey.operation.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.survey.operation.domain.SurveyPraise;
import org.dromara.survey.operation.mapper.SurveyPraiseMapper;
import org.dromara.survey.operation.service.ISurveyPraiseService;
import org.dromara.survey.operation.domain.dto.PraiseExtractDto;
import org.dromara.survey.operation.domain.dto.PraiseStatsDto;
import org.dromara.survey.operation.domain.dto.SurveyPraiseDto;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 表扬服务实现
 */
@Service
public class SurveyPraiseServiceImpl extends AbstractCrudService<SurveyPraiseMapper, SurveyPraise, SurveyPraiseDto>
    implements ISurveyPraiseService {

    /**
     * 构造表扬记录 CRUD 服务
     */
    public SurveyPraiseServiceImpl(SurveyPraiseMapper mapper) {
        super(mapper, SurveyPraise.class, SurveyPraiseDto.class);
    }

    /**
     * 查询表扬统计（本月数量、线上来源、科室与人员排行）
     */
    @Override
    public PraiseStatsDto stats() {
        List<SurveyPraise> all = baseMapper.selectList(Wrappers.lambdaQuery());
        // 全量查询后在内存聚合：本月数量按 occurTime 的年月匹配
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        long monthCount = all.stream().filter(p -> {
            if (p.getOccurTime() == null) {
                return false;
            }
            Calendar c = Calendar.getInstance();
            c.setTime(p.getOccurTime());
            return c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month;
        }).count();
        // 按来源统计线上（1）与线下（2）表扬数量
        long online = all.stream().filter(p -> Integer.valueOf(1).equals(p.getSource())).count();
        long offline = all.stream().filter(p -> Integer.valueOf(2).equals(p.getSource())).count();
        // 分别统计责任科室与表扬对象的出现次数，作为排行依据
        Map<String, Long> deptCounts = new LinkedHashMap<>();
        Map<String, Long> personCounts = new LinkedHashMap<>();
        for (SurveyPraise p : all) {
            if (p.getTargetDeptName() != null) {
                deptCounts.merge(p.getTargetDeptName(), 1L, Long::sum);
            }
            if (p.getTargetPerson() != null) {
                personCounts.merge(p.getTargetPerson(), 1L, Long::sum);
            }
        }
        // 组装统计结果，科室与人员排行由计数映射生成
        PraiseStatsDto dto = new PraiseStatsDto();
        dto.setTotalCount((long) all.size());
        dto.setMonthCount(monthCount);
        dto.setOnlineCount(online);
        dto.setOfflineCount(offline);
        dto.setDeptCount((long) deptCounts.size());
        dto.setDeptRanking(toRanking(deptCounts, "deptName"));
        dto.setPersonRanking(toRanking(personCounts, "person"));
        return dto;
    }

    /** AI 识别预填（关键词/规则抽取，未接模型时返回示例预填） */
    @Override
    public PraiseExtractDto aiExtract(String content) {
        PraiseExtractDto dto = new PraiseExtractDto();
        dto.setAiExtracted(1);
        String text = content == null ? "" : content;
        // 用关键词/正则规则抽取科室、人员、日期字段（未接入大模型时的本地兜底）
        Matcher dept = Pattern.compile("([\\u4e00-\\u9fa5]{1,10}(?:科|中心|门诊|科室|病房|病区))").matcher(text);
        if (dept.find()) {
            dto.setTargetDeptName(dept.group(1));
        }
        // 人员匹配：中文姓名后接 医生/大夫/护士/主任/老师/同志 等称谓
        Matcher person = Pattern.compile("([\\u4e00-\\u9fa5]{2,4})(?:医生|大夫|护士|主任|老师|同志)").matcher(text);
        if (person.find()) {
            dto.setTargetPerson(person.group(1));
        }
        // 日期匹配并归一化为 yyyy-MM-dd，未识别到则取当天
        Matcher date = Pattern.compile("(20\\d{2}[-/年]\\d{1,2}[-/月]\\d{1,2}日?)").matcher(text);
        if (date.find()) {
            dto.setOccurTime(date.group(1).replace("年", "-").replace("月", "-").replace("日", "").replace("/", "-"));
        } else {
            dto.setOccurTime(LocalDate.now().toString());
        }
        // 摘要截断至 120 字
        dto.setSummary(text.length() > 120 ? text.substring(0, 120) : text);
        // 按关键词判定表扬类型：1 感谢信 2 锦旗 3 红包 4 其他 5 线上
        if (text.contains("锦旗")) {
            dto.setPraiseType(2);
        } else if (text.contains("感谢信")) {
            dto.setPraiseType(1);
        } else if (text.contains("红包")) {
            dto.setPraiseType(3);
        } else if (text.contains("线上")) {
            dto.setPraiseType(5);
        } else {
            dto.setPraiseType(4);
        }
        return dto;
    }

    /**
     * 将计数映射转为 Top10 排行列表
     */
    private List<Map<String, Object>> toRanking(Map<String, Long> counts, String keyName) {
        // 按计数降序排序并截取 Top10
        List<Map.Entry<String, Long>> entries = new ArrayList<>(counts.entrySet());
        entries.sort(Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue).reversed());
        List<Map<String, Object>> result = new ArrayList<>();
        int limit = Math.min(entries.size(), 10);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put(keyName, entries.get(i).getKey());
            row.put("count", entries.get(i).getValue());
            result.add(row);
        }
        return result;
    }
}
