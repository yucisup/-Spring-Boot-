package com.rehab.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.entity.ExerciseAction;
import com.rehab.entity.PainFeedback;
import com.rehab.entity.PlanDetail;
import com.rehab.entity.TrainingSchedule;
import com.rehab.entity.TreatmentPlan;
import com.rehab.mapper.ExerciseActionMapper;
import com.rehab.mapper.PainFeedbackMapper;
import com.rehab.mapper.PlanDetailMapper;
import com.rehab.mapper.TrainingScheduleMapper;
import com.rehab.mapper.TreatmentPlanMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final TrainingScheduleMapper scheduleMapper;
    private final PlanDetailMapper detailMapper;
    private final ExerciseActionMapper actionMapper;
    private final TreatmentPlanMapper planMapper;
    private final PainFeedbackMapper painFeedbackMapper;
    private final PatientService patientService;

    public List<TrainingSchedule> list(Long patientId, LocalDate date, String status) {
        LambdaQueryWrapper<TrainingSchedule> qw = new LambdaQueryWrapper<>();
        qw.eq(patientId != null, TrainingSchedule::getPatientId, patientId);
        qw.eq(date != null, TrainingSchedule::getScheduleDate, date);
        qw.eq(status != null && !status.isBlank(), TrainingSchedule::getStatus, status);
        qw.orderByAsc(TrainingSchedule::getScheduleDate).orderByAsc(TrainingSchedule::getId);
        List<TrainingSchedule> list = scheduleMapper.selectList(qw);
        for (TrainingSchedule s : list) {
            enrich(s);
        }
        return list;
    }

    /**
     * 训练日历：聚合某患者某月的每日排期状态与疼痛评分。
     * 返回 [{date:"YYYY-MM-DD", total, done, pending, overdue, skipped, painMax?}, ...]
     */
    public List<Map<String, Object>> calendar(Long patientId, Integer year, Integer month) {
        patientService.assertCanAccess(patientId);
        LocalDate now = LocalDate.now();
        int y = year == null ? now.getYear() : year;
        int m = (month == null || month < 1 || month > 12) ? now.getMonthValue() : month;
        LocalDate start = LocalDate.of(y, m, 1);
        LocalDate end = start.plusMonths(1).minusDays(1);

        List<TrainingSchedule> schedules = scheduleMapper.selectList(new LambdaQueryWrapper<TrainingSchedule>()
                .eq(TrainingSchedule::getPatientId, patientId)
                .between(TrainingSchedule::getScheduleDate, start, end));

        Map<LocalDate, int[]> dayMap = new LinkedHashMap<>();
        for (TrainingSchedule s : schedules) {
            LocalDate d = s.getScheduleDate();
            if (d == null) {
                continue;
            }
            // [total, done, pending, overdue, skipped]
            int[] c = dayMap.computeIfAbsent(d, k -> new int[5]);
            c[0]++;
            String status = s.getStatus() == null ? "PENDING" : s.getStatus();
            if ("DONE".equals(status)) {
                c[1]++;
            } else if ("OVERDUE".equals(status)) {
                c[3]++;
            } else if ("SKIPPED".equals(status)) {
                c[4]++;
            } else {
                c[2]++;
            }
        }

        Map<LocalDate, Integer> painMap = new HashMap<>();
        List<PainFeedback> pains = painFeedbackMapper.selectList(new LambdaQueryWrapper<PainFeedback>()
                .eq(PainFeedback::getPatientId, patientId)
                .between(PainFeedback::getFeedbackTime, start.atStartOfDay(), end.plusDays(1).atStartOfDay()));
        for (PainFeedback pf : pains) {
            if (pf.getFeedbackTime() == null) {
                continue;
            }
            LocalDate d = pf.getFeedbackTime().toLocalDate();
            int level = pf.getPainLevel() == null ? 0 : pf.getPainLevel();
            Integer cur = painMap.get(d);
            if (cur == null || level > cur) {
                painMap.put(d, level);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<LocalDate, int[]> e : dayMap.entrySet()) {
            LocalDate d = e.getKey();
            int[] c = e.getValue();
            Map<String, Object> row = new HashMap<>();
            row.put("date", d.toString());
            row.put("total", c[0]);
            row.put("done", c[1]);
            row.put("pending", c[2]);
            row.put("overdue", c[3]);
            row.put("skipped", c[4]);
            Integer painMax = painMap.get(d);
            if (painMax != null) {
                row.put("painMax", painMax);
            }
            result.add(row);
        }
        result.sort(Comparator.comparing(r -> r.get("date").toString()));
        return result;
    }

    public TrainingSchedule updateStatus(Long id, String status) {
        TrainingSchedule s = scheduleMapper.selectById(id);
        if (s == null) {
            throw new BusinessException(404, "排期不存在");
        }
        s.setStatus(status);
        scheduleMapper.updateById(s);
        return s;
    }

    private void enrich(TrainingSchedule s) {
        if (s.getPlanDetailId() != null) {
            PlanDetail d = detailMapper.selectById(s.getPlanDetailId());
            if (d != null) {
                s.setSets(d.getSets());
                s.setReps(d.getReps());
                s.setDurationMin(d.getDurationMin());
                s.setHoldSeconds(d.getHoldSeconds());
                if (d.getActionId() != null) {
                    s.setActionId(d.getActionId());
                    ExerciseAction a = actionMapper.selectById(d.getActionId());
                    if (a != null) {
                        s.setActionName(a.getName());
                        s.setVideoId(a.getVideoId());
                    }
                }
            }
        }
        if (s.getPlanId() != null) {
            TreatmentPlan p = planMapper.selectById(s.getPlanId());
            if (p != null) {
                s.setPlanName(p.getName());
            }
        }
    }
}
