package com.rehab.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
    private List<@NotNull @Valid GoalReview> goalReviews;

    public record GoalReview(
            @NotNull Long goalId,
            @NotNull @Pattern(regexp = "ACHIEVED|NOT_ACHIEVED", message = "请选择目标达成结果") String status) {
    }
}
