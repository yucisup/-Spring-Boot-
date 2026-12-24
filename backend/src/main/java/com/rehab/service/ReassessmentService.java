package com.rehab.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rehab.common.BusinessException;
import com.rehab.dto.ReassessmentRequest;
import com.rehab.entity.ReassessmentRecord;
import com.rehab.mapper.ReassessmentRecordMapper;
import com.rehab.mapper.StatsMapper;
import com.rehab.vo.ScoreResultVO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReassessmentService {

    private final ReassessmentRecordMapper reassessMapper;
    private final AssessmentService assessmentService;
    private final AlertService alertService;
    private final PatientService patientService;
    private final StatsMapper statsMapper;
    private final ObjectMapper objectMapper;
    private final PlanGoalService goalService;

    @Transactional
    public Map<String, Object> submit(ReassessmentRequest req) {
        ScoreResultVO score = assessmentService.computeScore(req.getScaleId(), req.getAnswers());

        // 取上次得分（初评/历次复评中的最新一条，作为对比基线）
        BigDecimal previous = null;
        Map<String, Object> base = statsMapper.improvement(req.getPatientId(), req.getScaleId());
        if (base != null && base.get("latestScore") != null) {
            previous = new BigDecimal(base.get("latestScore").toString());
        }

        ReassessmentRecord record = new ReassessmentRecord();
        record.setPatientId(req.getPatientId());
        record.setPlanId(req.getPlanId());
        record.setScaleId(req.getScaleId());
        record.setTherapistId(req.getTherapistId());
        record.setTotalScore(score.getTotalScore());
        record.setConclusion(req.getConclusion());
        record.setAssessDate(LocalDateTime.now());
        try {
            record.setScoreDetail(objectMapper.writeValueAsString(score.getItemScores()));
        } catch (Exception e) {
            record.setScoreDetail("[]");
        }
        reassessMapper.insert(record);
        if (req.getGoalReviews() != null && !req.getGoalReviews().isEmpty()) {
            goalService.review(record, req.getGoalReviews());
        }

        BigDecimal improvement = previous == null ? null : score.getTotalScore().subtract(previous);
        // 功能退步预警
        if (improvement != null && improvement.signum() < 0) {
            alertService.create(req.getPatientId(), "SCORE_DECLINE", "HIGH",
                    "患者 " + patientService.realName(req.getPatientId()) + " 复评得分较上次下降 "
                            + improvement.abs() + " 分，请评估并调整计划");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("record", record);
        result.put("previousScore", previous);
        result.put("improvement", improvement);
        return result;
    }

    public List<ReassessmentRecord> list(Long patientId) {
        LambdaQueryWrapper<ReassessmentRecord> qw = new LambdaQueryWrapper<>();
        qw.eq(patientId != null, ReassessmentRecord::getPatientId, patientId);
        qw.orderByDesc(ReassessmentRecord::getAssessDate);
        List<ReassessmentRecord> records = reassessMapper.selectList(qw);
        for (ReassessmentRecord r : records) {
            r.setPatientName(patientService.realName(r.getPatientId()));
        }
        return records;
    }

    public ReassessmentRecord get(Long id) {
        ReassessmentRecord r = reassessMapper.selectById(id);
        if (r == null) {
            throw new BusinessException(404, "复评记录不存在");
        }
        r.setPatientName(patientService.realName(r.getPatientId()));
        return r;
    }
}
