package com.rehab.dto;

import java.time.LocalDate;

import lombok.Data;

@Data
public class ScheduleGenerateRequest {
    private LocalDate startDate;
    private LocalDate endDate;
}
