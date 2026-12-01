package com.rehab.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssessmentSubmitRequest {
    @NotNull(message = "患者不能为空")
    private Long patientId;
    @NotNull(message = "量表不能为空")
    private Long scaleId;
    private Long therapistId;
    private String stage;
    private String note;
    private List<AnswerDto> answers;
}
