package com.rehab.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("plan_adjustment")
public class PlanAdjustment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long patientId;
    private Long therapistId;
    private String reason;
    private String adjustContent;
    private LocalDateTime adjustDate;
}
