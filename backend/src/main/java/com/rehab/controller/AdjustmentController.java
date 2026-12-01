package com.rehab.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.dto.AdjustmentRequest;
import com.rehab.entity.PlanAdjustment;
import com.rehab.service.AdjustmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/adjustments")
@RequiredArgsConstructor
public class AdjustmentController {

    private final AdjustmentService adjustmentService;

    @PostMapping
    public Result<PlanAdjustment> create(@Valid @RequestBody AdjustmentRequest req) {
        return Result.ok(adjustmentService.create(req));
    }

    @GetMapping
    public Result<List<PlanAdjustment>> list(@RequestParam(required = false) Long planId) {
        return Result.ok(adjustmentService.list(planId));
    }
}
