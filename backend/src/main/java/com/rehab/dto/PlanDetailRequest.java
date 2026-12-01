package com.rehab.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PlanDetailRequest {
    @NotNull(message = "动作不能为空")
    private Long actionId;
    private Long equipmentId;
    private Integer sets;
    private Integer reps;
    private Integer durationMin;
    private Integer holdSeconds;
    private Integer sortOrder;
    private String remark;
}
