package com.rehab.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.dto.AssessmentSubmitRequest;
import com.rehab.dto.CalculateRequest;
import com.rehab.entity.AssessmentRecord;
import com.rehab.service.AssessmentService;
import com.rehab.vo.ScoreResultVO;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/assessments")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentService assessmentService;

    @PostMapping("/calculate")
    public Result<ScoreResultVO> calculate(@Valid @RequestBody CalculateRequest req) {
        return Result.ok(assessmentService.calculate(req));
    }

    @PostMapping
    public Result<AssessmentRecord> submit(@Valid @RequestBody AssessmentSubmitRequest req) {
        return Result.ok(assessmentService.submit(req));
    }

    @GetMapping
    public Result<List<AssessmentRecord>> list(@RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long scaleId) {
        return Result.ok(assessmentService.list(patientId, scaleId));
    }

    @GetMapping("/{id}")
    public Result<AssessmentRecord> get(@PathVariable Long id) {
        return Result.ok(assessmentService.get(id));
    }
}
