package com.rehab.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("training_check_in")
public class TrainingCheckIn {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scheduleId;
    private Long planDetailId;
    private Long patientId;
    private Long actionId;
    private LocalDateTime checkInTime;
    private Integer durationMin;
    private Integer completion;
    private Integer painLevel;
    private String painLocation;
    private String painType;
    private String note;
    private LocalDateTime createdAt;

    /** 患者姓名(冗余展示) */
    @TableField(exist = false)
    private String patientName;
    /** 动作名称(冗余展示) */
    @TableField(exist = false)
    private String actionName;
}
