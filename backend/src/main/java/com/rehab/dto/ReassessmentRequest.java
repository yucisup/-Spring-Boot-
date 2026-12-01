package com.rehab.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReassessmentRequest {
    @NotNull(message = "患者不能为空")
    private Long patientId;
    private Long planId;
    @NotNull(message = "量表不能为空")
    private Long scaleId;
    private Long therapistId;
    private List<AnswerDto> answers;
    private String conclusion;
}
