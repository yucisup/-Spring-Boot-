package com.rehab.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CheckInRequest {
    private Long scheduleId;
    private Long planDetailId;
    @NotNull(message = "患者不能为空")
    private Long patientId;
    private Long actionId;
    private Integer durationMin;
    private Integer completion;
    private Integer painLevel;
    private String painLocation;
    private String painType;
    private String note;
}
