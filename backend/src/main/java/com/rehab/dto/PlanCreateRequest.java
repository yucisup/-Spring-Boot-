package com.rehab.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PlanCreateRequest {
    @NotNull(message = "患者不能为空")
    private Long patientId;
    private Long therapistId;
    private Long templateId;
    @NotBlank(message = "计划名称不能为空")
    private String name;
    private Integer stage;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer frequencyPerWeek;
    private String remark;
    private List<PlanDetailRequest> details;
}
