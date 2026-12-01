package com.rehab.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.dto.CheckInRequest;
import com.rehab.entity.PainFeedback;
import com.rehab.entity.TrainingCheckIn;
import com.rehab.service.CheckInService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CheckInController {

    private final CheckInService checkInService;

    @PostMapping("/checkins")
    public Result<TrainingCheckIn> create(@Valid @RequestBody CheckInRequest req) {
        return Result.ok(checkInService.create(req));
    }

    @GetMapping("/checkins")
    public Result<List<TrainingCheckIn>> list(@RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long actionId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return Result.ok(checkInService.list(patientId, actionId, start, end));
    }

    @GetMapping("/checkins/{id}")
    public Result<TrainingCheckIn> get(@PathVariable Long id) {
        return Result.ok(checkInService.get(id));
    }

    @GetMapping("/pain-feedback")
    public Result<List<PainFeedback>> painFeedback(@RequestParam(required = false) Long patientId) {
        return Result.ok(checkInService.painFeedback(patientId));
    }
}
