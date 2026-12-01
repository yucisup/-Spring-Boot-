package com.rehab.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.entity.AssessmentScale;
import com.rehab.service.ScaleService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/scales")
@RequiredArgsConstructor
public class ScaleController {

    private final ScaleService scaleService;

    @GetMapping
    public Result<List<AssessmentScale>> list() {
        return Result.ok(scaleService.list());
    }

    @GetMapping("/{id}")
    public Result<AssessmentScale> get(@PathVariable Long id) {
        return Result.ok(scaleService.get(id));
    }

    @PostMapping
    public Result<AssessmentScale> create(@RequestBody AssessmentScale scale) {
        return Result.ok(scaleService.create(scale));
    }

    @PutMapping("/{id}")
    public Result<AssessmentScale> update(@PathVariable Long id, @RequestBody AssessmentScale scale) {
        return Result.ok(scaleService.update(id, scale));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        scaleService.delete(id);
        return Result.ok();
    }
}
