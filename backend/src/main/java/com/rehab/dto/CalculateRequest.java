package com.rehab.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CalculateRequest {
    @NotNull(message = "量表不能为空")
    private Long scaleId;
    private List<AnswerDto> answers;
}
