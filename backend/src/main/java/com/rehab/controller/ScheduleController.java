package com.rehab.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.entity.TrainingSchedule;
import com.rehab.service.ScheduleService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    public Result<List<TrainingSchedule>> list(@RequestParam(required = false) Long patientId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String status) {
        return Result.ok(scheduleService.list(patientId, date, status));
    }

    @GetMapping("/calendar")
    public Result<List<Map<String, Object>>> calendar(@RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return Result.ok(scheduleService.calendar(patientId, year, month));
    }

    @PutMapping("/{id}/status")
    public Result<TrainingSchedule> updateStatus(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        return Result.ok(scheduleService.updateStatus(id, body.get("status")));
    }
}
