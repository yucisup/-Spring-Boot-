package com.rehab.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("reassessment_record")
public class ReassessmentRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long planId;
    private Long scaleId;
    private Long therapistId;
    private BigDecimal totalScore;
    private String scoreDetail;
    private String conclusion;
    private LocalDateTime assessDate;
    private LocalDateTime createdAt;
}
