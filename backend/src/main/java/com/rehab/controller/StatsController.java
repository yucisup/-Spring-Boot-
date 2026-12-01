package com.rehab.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.service.StatsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statsService.overview());
    }

    @GetMapping("/compliance")
    public Result<Map<String, Object>> compliance(@RequestParam(required = false) Long patientId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return Result.ok(statsService.compliance(patientId, start, end));
    }

    @GetMapping("/improvement")
    public Result<Object> improvement(@RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long scaleId) {
        return Result.ok(statsService.improvement(patientId, scaleId));
    }

    @GetMapping("/therapist-workload")
    public Result<Map<String, Object>> workload(@RequestParam(required = false) Long therapistId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return Result.ok(statsService.workload(therapistId, start, end));
    }

    @GetMapping("/pain-trend")
    public Result<List<Map<String, Object>>> painTrend(@RequestParam(required = false) Long patientId) {
        return Result.ok(statsService.painTrend(patientId));
    }
}
