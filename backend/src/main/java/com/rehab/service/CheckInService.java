package com.rehab.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rehab.common.BusinessException;
import com.rehab.dto.CheckInRequest;
import com.rehab.entity.PainFeedback;
import com.rehab.entity.TrainingCheckIn;
import com.rehab.entity.TrainingSchedule;
import com.rehab.mapper.PainFeedbackMapper;
import com.rehab.mapper.TrainingCheckInMapper;
import com.rehab.mapper.TrainingScheduleMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckInService {

    private final TrainingCheckInMapper checkInMapper;
    private final TrainingScheduleMapper scheduleMapper;
    private final PainFeedbackMapper painFeedbackMapper;
    private final AlertService alertService;
    private final PatientService patientService;

    @Transactional
    public TrainingCheckIn create(CheckInRequest req) {
        TrainingCheckIn checkIn = new TrainingCheckIn();
        checkIn.setScheduleId(req.getScheduleId());
        checkIn.setPlanDetailId(req.getPlanDetailId());
        checkIn.setPatientId(req.getPatientId());
        checkIn.setActionId(req.getActionId());
        checkIn.setCheckInTime(LocalDateTime.now());
        checkIn.setDurationMin(req.getDurationMin() == null ? 0 : req.getDurationMin());
        checkIn.setCompletion(req.getCompletion() == null ? 100 : req.getCompletion());
        checkIn.setPainLevel(req.getPainLevel() == null ? 0 : req.getPainLevel());
        checkIn.setPainLocation(req.getPainLocation());
        checkIn.setPainType(req.getPainType());
        checkIn.setNote(req.getNote());
        checkInMapper.insert(checkIn);

        // 1) 关联排期置为已完成
        if (req.getScheduleId() != null) {
            TrainingSchedule schedule = scheduleMapper.selectById(req.getScheduleId());
            if (schedule != null) {
                scheduleMapper.update(null, new LambdaUpdateWrapper<TrainingSchedule>()
                        .eq(TrainingSchedule::getId, req.getScheduleId())
                        .set(TrainingSchedule::getStatus, "DONE"));
            }
        }

        // 2) 疼痛反馈
        int pain = checkIn.getPainLevel() == null ? 0 : checkIn.getPainLevel();
        if (pain > 0) {
            PainFeedback feedback = new PainFeedback();
            feedback.setCheckInId(checkIn.getId());
            feedback.setPatientId(checkIn.getPatientId());
            feedback.setPainLevel(pain);
            feedback.setPainLocation(checkIn.getPainLocation());
            feedback.setPainType(checkIn.getPainType());
            feedback.setNote(checkIn.getNote());
            feedback.setFeedbackTime(LocalDateTime.now());
            painFeedbackMapper.insert(feedback);

            // 3) 疼痛预警
            String name = patientService.realName(checkIn.getPatientId());
            if (pain >= 4) {
                alertService.create(checkIn.getPatientId(), "PAIN", "HIGH",
                        "患者 " + name + " 训练后疼痛评分达到 " + pain + " 分，请立即关注");
            } else if (pain >= 1) {
                alertService.create(checkIn.getPatientId(), "PAIN", "MEDIUM",
                        "患者 " + name + " 训练后疼痛评分 " + pain + " 分，请关注");
            }
        }
        return checkIn;
    }

    public List<TrainingCheckIn> list(Long patientId, Long actionId, LocalDate start, LocalDate end) {
        LambdaQueryWrapper<TrainingCheckIn> qw = new LambdaQueryWrapper<>();
        qw.eq(patientId != null, TrainingCheckIn::getPatientId, patientId);
        qw.eq(actionId != null, TrainingCheckIn::getActionId, actionId);
        if (start != null) {
            qw.ge(TrainingCheckIn::getCheckInTime, start.atStartOfDay());
        }
        if (end != null) {
            qw.le(TrainingCheckIn::getCheckInTime, end.plusDays(1).atStartOfDay());
        }
        qw.orderByDesc(TrainingCheckIn::getCheckInTime);
        List<TrainingCheckIn> records = checkInMapper.selectList(qw);
        for (TrainingCheckIn c : records) {
            c.setPatientName(patientService.realName(c.getPatientId()));
        }
        return records;
    }

    public TrainingCheckIn get(Long id) {
        TrainingCheckIn c = checkInMapper.selectById(id);
        if (c == null) {
            throw new BusinessException(404, "打卡记录不存在");
        }
        c.setPatientName(patientService.realName(c.getPatientId()));
        return c;
    }

    public List<PainFeedback> painFeedback(Long patientId) {
        LambdaQueryWrapper<PainFeedback> qw = new LambdaQueryWrapper<>();
        qw.eq(patientId != null, PainFeedback::getPatientId, patientId);
        qw.orderByDesc(PainFeedback::getFeedbackTime);
        List<PainFeedback> records = painFeedbackMapper.selectList(qw);
        for (PainFeedback f : records) {
            f.setPatientName(patientService.realName(f.getPatientId()));
        }
        return records;
    }

}
