package com.rehab.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.entity.ExerciseAction;
import com.rehab.entity.PlanDetail;
import com.rehab.entity.TrainingSchedule;
import com.rehab.entity.TreatmentPlan;
import com.rehab.mapper.ExerciseActionMapper;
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
