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
import com.rehab.entity.ExerciseAction;
import com.rehab.service.ActionService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/actions")
@RequiredArgsConstructor
public class ActionController {

    private final ActionService actionService;

    @GetMapping
    public Result<List<ExerciseAction>> list() {
        return Result.ok(actionService.list());
    }

    @GetMapping("/{id}")
    public Result<ExerciseAction> get(@PathVariable Long id) {
        return Result.ok(actionService.get(id));
    }

    @PostMapping
    public Result<ExerciseAction> create(@RequestBody ExerciseAction action) {
        return Result.ok(actionService.create(action));
    }

    @PutMapping("/{id}")
    public Result<ExerciseAction> update(@PathVariable Long id, @RequestBody ExerciseAction action) {
        return Result.ok(actionService.update(id, action));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        actionService.delete(id);
        return Result.ok();
    }
}
