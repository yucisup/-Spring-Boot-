package com.rehab.service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.entity.Alert;
import com.rehab.entity.Patient;
import com.rehab.entity.TrainingSchedule;
import com.rehab.mapper.AlertMapper;
import com.rehab.mapper.PatientMapper;
import com.rehab.mapper.StatsMapper;
import com.rehab.mapper.TrainingScheduleMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 预警定时任务：每日 9 点扫描逾期排期与依从率。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlertScheduler {

    private final TrainingScheduleMapper scheduleMapper;
    private final PatientMapper patientMapper;
    private final StatsMapper statsMapper;
    private final AlertMapper alertMapper;
    private final AlertService alertService;
    private final PatientService patientService;

    @Scheduled(cron = "0 0 9 * * ?")
    public void scanOverdue() {
        LocalDate today = LocalDate.now();
        List<TrainingSchedule> overdue = scheduleMapper.selectList(
                new LambdaQueryWrapper<TrainingSchedule>()
                        .eq(TrainingSchedule::getStatus, "PENDING")
                        .lt(TrainingSchedule::getScheduleDate, today));
        Set<Long> patients = new HashSet<>();
        for (TrainingSchedule s : overdue) {
            s.setStatus("OVERDUE");
            scheduleMapper.updateById(s);
            patients.add(s.getPatientId());
        }
        for (Long pid : patients) {
            alertService.create(pid, "OVERDUE", "MEDIUM",
                    "患者 " + patientService.realName(pid) + " 存在逾期未完成的训练任务，请跟进");
        }
        if (!patients.isEmpty()) {
            log.info("生成逾期预警 {} 条", patients.size());
        }
    }

    @Scheduled(cron = "0 0 9 * * ?")
    public void scanCompliance() {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);
        List<Patient> patients = patientMapper.selectList(null);
        for (Patient p : patients) {
            // 去重：存在未读依从预警则跳过
            Long unread = alertMapper.selectCount(new LambdaQueryWrapper<Alert>()
                    .eq(Alert::getPatientId, p.getId())
                    .eq(Alert::getAlertType, "COMPLIANCE")
                    .eq(Alert::getIsRead, 0));
            if (unread != null && unread > 0) {
                continue;
            }
            var m = statsMapper.compliance(p.getId(), weekStart, today);
            if (m == null) {
                continue;
            }
            long done = m.get("done") == null ? 0 : ((Number) m.get("done")).longValue();
            long total = m.get("total") == null ? 0 : ((Number) m.get("total")).longValue();
            if (total > 0 && done * 100 / total < 80) {
                alertService.create(p.getId(), "COMPLIANCE", "LOW",
                        "患者 " + patientService.realName(p.getId()) + " 近 7 天依从率为 "
                                + (done * 100 / total) + "%，低于 80% 阈值");
            }
        }
    }
}
