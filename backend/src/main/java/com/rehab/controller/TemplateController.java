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
import com.rehab.entity.PlanTemplate;
import com.rehab.service.TemplateService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @GetMapping
    public Result<List<PlanTemplate>> list(@RequestParam(required = false) String category) {
        return Result.ok(templateService.list(category));
    }

    @GetMapping("/{id}")
    public Result<PlanTemplate> get(@PathVariable Long id) {
        return Result.ok(templateService.get(id));
    }

    @PostMapping
    public Result<PlanTemplate> create(@RequestBody PlanTemplate template) {
        return Result.ok(templateService.create(template));
    }

    @PutMapping("/{id}")
    public Result<PlanTemplate> update(@PathVariable Long id, @RequestBody PlanTemplate template) {
        return Result.ok(templateService.update(id, template));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return Result.ok();
    }
}
