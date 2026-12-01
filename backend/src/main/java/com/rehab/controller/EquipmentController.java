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
import com.rehab.entity.Equipment;
import com.rehab.service.EquipmentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/equipment")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;

    @GetMapping
    public Result<List<Equipment>> list() {
        return Result.ok(equipmentService.list());
    }

    @GetMapping("/{id}")
    public Result<Equipment> get(@PathVariable Long id) {
        return Result.ok(equipmentService.get(id));
    }

    @PostMapping
    public Result<Equipment> create(@RequestBody Equipment equipment) {
        return Result.ok(equipmentService.create(equipment));
    }

    @PutMapping("/{id}")
    public Result<Equipment> update(@PathVariable Long id, @RequestBody Equipment equipment) {
        return Result.ok(equipmentService.update(id, equipment));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return Result.ok();
    }
}
