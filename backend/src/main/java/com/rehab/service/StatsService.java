package com.rehab.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.rehab.mapper.AssessmentScaleMapper;
import com.rehab.mapper.StatsMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final StatsMapper statsMapper;
    private final AssessmentScaleMapper scaleMapper;

    public Map<String, Object> overview() {
        LocalDateTime weekStart = LocalDate.now().minusDays(7).atStartOfDay();
        Map<String, Object> map = statsMapper.overview(weekStart.toString().replace('T', ' '));
        return map == null ? new HashMap<>() : map;
    }

    /** 训练依从率 = 已完成排期数 / 应完成排期数 */
    public Map<String, Object> compliance(Long patientId, LocalDate start, LocalDate end) {
        Map<String, Object> result = new HashMap<>();
        if (patientId == null) {
            result.put("done", 0);
            result.put("total", 0);
            result.put("rate", BigDecimal.ZERO);
            return result;
        }
        LocalDate s = start == null ? LocalDate.now().minusDays(30) : start;
        LocalDate e = end == null ? LocalDate.now() : end;
        Map<String, Object> m = statsMapper.compliance(patientId, s, e);
        long done = m == null || m.get("done") == null ? 0 : ((Number) m.get("done")).longValue();
        long total = m == null || m.get("total") == null ? 0 : ((Number) m.get("total")).longValue();
        BigDecimal rate = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(done).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        result.put("done", done);
        result.put("total", total);
        result.put("rate", rate);
        return result;
    }

    /** 功能改善幅度 */
    public Object improvement(Long patientId, Long scaleId) {
        if (patientId == null) {
            return new ArrayList<>();
        }
        if (scaleId != null) {
            return singleImprovement(patientId, scaleId);
        }
        List<Map<String, Object>> scales = statsMapper.assessedScaleIds(patientId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> sc : scales) {
            Object id = sc.get("scaleId");
            if (id == null) {
                continue;
            }
            list.add(singleImprovement(patientId, Long.valueOf(id.toString())));
        }
        return list;
    }

    private Map<String, Object> singleImprovement(Long patientId, Long scaleId) {
        Map<String, Object> m = statsMapper.improvement(patientId, scaleId);
        Map<String, Object> result = new HashMap<>();
        result.put("scaleId", scaleId);
        String scaleName = scaleMapper.selectById(scaleId) == null ? "" : scaleMapper.selectById(scaleId).getName();
        result.put("scaleName", scaleName);
        BigDecimal initial = m == null || m.get("initialScore") == null ? null
                : new BigDecimal(m.get("initialScore").toString());
        BigDecimal latest = m == null || m.get("latestScore") == null ? null
                : new BigDecimal(m.get("latestScore").toString());
        result.put("initialScore", initial);
        result.put("latestScore", latest);
        result.put("improvement", initial == null || latest == null ? null : latest.subtract(initial));
        return result;
    }

    /** 治疗师工作量 */
    public Map<String, Object> workload(Long therapistId, LocalDate start, LocalDate end) {
        if (therapistId == null) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("patientCount", 0);
            empty.put("planCount", 0);
            empty.put("reassessCount", 0);
            empty.put("checkInCount", 0);
            return empty;
        }
        LocalDate s = start == null ? LocalDate.now().minusDays(30) : start;
        LocalDate e = end == null ? LocalDate.now() : end;
        Map<String, Object> m = statsMapper.workload(therapistId,
                s.atStartOfDay().toString().replace('T', ' '),
                e.plusDays(1).atStartOfDay().toString().replace('T', ' '));
        return m == null ? new HashMap<>() : m;
    }

    public List<Map<String, Object>> painTrend(Long patientId) {
        if (patientId == null) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> list = statsMapper.painTrend(patientId);
        return list == null ? new ArrayList<>() : list;
    }
}
