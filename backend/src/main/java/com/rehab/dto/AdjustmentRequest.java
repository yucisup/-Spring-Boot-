package com.rehab.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdjustmentRequest {
    @NotNull(message = "计划不能为空")
    private Long planId;
    @NotNull(message = "患者不能为空")
    private Long patientId;
    private Long therapistId;
    private String reason;
    private String adjustContent;
}
