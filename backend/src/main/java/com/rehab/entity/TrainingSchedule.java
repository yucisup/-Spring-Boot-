package com.rehab.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("training_schedule")
public class TrainingSchedule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long planDetailId;
    private Long patientId;
    private LocalDate scheduleDate;
    private Integer weekDay;
    private String remindTime;
    private String status;
    private LocalDateTime createdAt;

    @TableField(exist = false)
    private Long actionId;
    @TableField(exist = false)
    private String actionName;
    @TableField(exist = false)
    private Integer sets;
    @TableField(exist = false)
    private Integer reps;
    @TableField(exist = false)
    private Integer durationMin;
    @TableField(exist = false)
    private Integer holdSeconds;
    @TableField(exist = false)
    private Long videoId;
    @TableField(exist = false)
    private String planName;
}
