package com.rehab.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rehab.common.Result;
import com.rehab.entity.Patient;
import com.rehab.service.PatientService;
import com.rehab.vo.PatientVO;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @GetMapping
    public Result<List<PatientVO>> list() {
        return Result.ok(patientService.list());
    }

    @GetMapping("/{id}")
    public Result<PatientVO> get(@PathVariable Long id) {
        return Result.ok(patientService.get(id));
    }

    @PostMapping
    public Result<PatientVO> create(@RequestBody Patient patient) {
        return Result.ok(patientService.create(patient));
    }

    @PutMapping("/{id}")
    public Result<PatientVO> update(@PathVariable Long id, @RequestBody Patient patient) {
        return Result.ok(patientService.update(id, patient));
    }
}
