package com.rehab.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.dto.ReassessmentRequest;
import com.rehab.entity.ReassessmentRecord;
import com.rehab.service.ReassessmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reassessments")
@RequiredArgsConstructor
public class ReassessmentController {

    private final ReassessmentService reassessmentService;

    @PostMapping
    public Result<Map<String, Object>> submit(@Valid @RequestBody ReassessmentRequest req) {
        return Result.ok(reassessmentService.submit(req));
    }

    @GetMapping
    public Result<List<ReassessmentRecord>> list(@RequestParam(required = false) Long patientId) {
        return Result.ok(reassessmentService.list(patientId));
    }

    @GetMapping("/{id}")
    public Result<ReassessmentRecord> get(@PathVariable Long id) {
        return Result.ok(reassessmentService.get(id));
    }
}
