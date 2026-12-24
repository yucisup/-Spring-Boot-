package com.rehab.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.dto.AdjustmentRequest;
import com.rehab.entity.PlanAdjustment;
import com.rehab.entity.TreatmentPlan;
import com.rehab.mapper.PlanAdjustmentMapper;
import com.rehab.mapper.TreatmentPlanMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdjustmentService {

    private final PlanAdjustmentMapper adjustmentMapper;
    private final TreatmentPlanMapper planMapper;
    private final PatientService patientService;

    @Transactional
    public PlanAdjustment create(AdjustmentRequest req) {
        PlanAdjustment adjustment = new PlanAdjustment();
        adjustment.setPlanId(req.getPlanId());
        adjustment.setPatientId(req.getPatientId());
        adjustment.setTherapistId(req.getTherapistId());
        adjustment.setReason(req.getReason());
        adjustment.setAdjustContent(req.getAdjustContent());
        adjustment.setAdjustDate(LocalDateTime.now());
        adjustmentMapper.insert(adjustment);

        // 计划状态置为 ADJUSTED
        TreatmentPlan plan = planMapper.selectById(req.getPlanId());
        if (plan != null) {
            plan.setStatus("ADJUSTED");
            planMapper.updateById(plan);
        }
        return adjustment;
    }

    public List<PlanAdjustment> list(Long planId) {
        LambdaQueryWrapper<PlanAdjustment> qw = new LambdaQueryWrapper<>();
        qw.eq(planId != null, PlanAdjustment::getPlanId, planId);
        qw.orderByDesc(PlanAdjustment::getAdjustDate);
        List<PlanAdjustment> records = adjustmentMapper.selectList(qw);
        for (PlanAdjustment a : records) {
            a.setPatientName(patientService.realName(a.getPatientId()));
            if (a.getPlanId() != null) {
                TreatmentPlan plan = planMapper.selectById(a.getPlanId());
                if (plan != null) {
                    a.setPlanName(plan.getName());
                }
            }
        }
        return records;
    }
}
