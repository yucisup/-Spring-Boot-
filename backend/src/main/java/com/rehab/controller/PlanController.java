package com.rehab.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.dto.PlanCreateRequest;
import com.rehab.dto.PlanDetailSaveRequest;
import com.rehab.dto.PlanGoalRequest;
import com.rehab.dto.ScheduleGenerateRequest;
import com.rehab.entity.PlanDetail;
import com.rehab.entity.PlanGoal;
import com.rehab.entity.TreatmentPlan;
import com.rehab.service.PlanService;
import com.rehab.service.PlanGoalService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;
    private final PlanGoalService goalService;

    @PostMapping
    public Result<TreatmentPlan> create(@Valid @RequestBody PlanCreateRequest req) {
        return Result.ok(planService.create(req));
    }

    @GetMapping
    public Result<List<TreatmentPlan>> list(@RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long therapistId) {
        return Result.ok(planService.list(patientId, therapistId));
    }

    @GetMapping("/{id}")
    public Result<TreatmentPlan> get(@PathVariable Long id) {
        return Result.ok(planService.get(id));
    }

    @PutMapping("/{id}")
    public Result<TreatmentPlan> update(@PathVariable Long id, @RequestBody PlanCreateRequest req) {
        return Result.ok(planService.update(id, req));
    }

    @PutMapping("/{id}/status")
    public Result<TreatmentPlan> updateStatus(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        return Result.ok(planService.updateStatus(id, body.get("status")));
    }

    @PostMapping("/{id}/schedule")
    public Result<Integer> generateSchedule(@PathVariable Long id, @RequestBody ScheduleGenerateRequest req) {
        return Result.ok(planService.generateSchedule(id, req));
    }

    @GetMapping("/{id}/goals")
    public Result<List<PlanGoal>> goals(@PathVariable Long id) {
        return Result.ok(goalService.list(id));
    }

    @PostMapping("/{id}/goals")
    public Result<PlanGoal> addGoal(@PathVariable Long id, @Valid @RequestBody PlanGoalRequest req) {
        return Result.ok(goalService.create(id, req));
    }

    @PutMapping("/{id}/goals/{goalId}")
    public Result<Void> updateGoal(@PathVariable Long id, @PathVariable Long goalId,
            @Valid @RequestBody PlanGoalRequest req) {
        goalService.update(id, goalId, req);
        return Result.ok();
    }

    @DeleteMapping("/{id}/goals/{goalId}")
    public Result<Void> deleteGoal(@PathVariable Long id, @PathVariable Long goalId) {
        goalService.delete(id, goalId);
        return Result.ok();
    }

    // ============ 跟练动作明细 (患者自助 / 管理端共用) ============

    /** 查询计划下的跟练动作 */
    @GetMapping("/{id}/details")
    public Result<List<PlanDetail>> listDetails(@PathVariable Long id) {
        return Result.ok(planService.listDetails(id));
    }

    /** 新增跟练动作 (患者自助添加时 source 自动记为 PATIENT) */
    @PostMapping("/{id}/details")
    public Result<PlanDetail> addDetail(@PathVariable Long id, @RequestBody PlanDetailSaveRequest req) {
        return Result.ok(planService.addDetail(id, req));
    }

    /** 修改跟练动作 (患者仅可改自己添加的) */
    @PutMapping("/{id}/details/{detailId}")
    public Result<PlanDetail> updateDetail(@PathVariable Long id, @PathVariable Long detailId,
            @RequestBody PlanDetailSaveRequest req) {
        return Result.ok(planService.updateDetail(id, detailId, req));
    }

    /** 删除跟练动作 (患者仅可删自己添加的) */
    @DeleteMapping("/{id}/details/{detailId}")
    public Result<Void> deleteDetail(@PathVariable Long id, @PathVariable Long detailId) {
        planService.deleteDetail(id, detailId);
        return Result.ok();
    }
}
