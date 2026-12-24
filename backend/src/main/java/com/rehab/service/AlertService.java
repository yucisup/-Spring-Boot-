package com.rehab.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rehab.common.BusinessException;
import com.rehab.entity.Alert;
import com.rehab.mapper.AlertMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertMapper alertMapper;
    private final PatientService patientService;

    public List<Alert> list(Long patientId, Integer isRead) {
        LambdaQueryWrapper<Alert> qw = new LambdaQueryWrapper<>();
        qw.eq(patientId != null, Alert::getPatientId, patientId);
        qw.eq(isRead != null, Alert::getIsRead, isRead);
        qw.orderByDesc(Alert::getCreatedAt);
        List<Alert> alerts = alertMapper.selectList(qw);
        for (Alert a : alerts) {
            a.setPatientName(patientService.realName(a.getPatientId()));
        }
        return alerts;
    }

    public void markRead(Long id) {
        Alert alert = alertMapper.selectById(id);
        if (alert == null) {
            throw new BusinessException(404, "预警不存在");
        }
        alertMapper.update(null, new LambdaUpdateWrapper<Alert>()
                .eq(Alert::getId, id).set(Alert::getIsRead, 1));
    }

    /** 创建预警（供打卡/复评/定时任务调用） */
    public Alert create(Long patientId, String alertType, String level, String content) {
        Alert alert = new Alert();
        alert.setPatientId(patientId);
        alert.setAlertType(alertType);
        alert.setLevel(level);
        alert.setContent(content);
        alert.setIsRead(0);
        alertMapper.insert(alert);
        return alert;
    }

}
