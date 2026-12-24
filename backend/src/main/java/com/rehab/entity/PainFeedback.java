package com.rehab.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("pain_feedback")
public class PainFeedback {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long checkInId;
    private Long patientId;
    private Integer painLevel;
    private String painLocation;
    private String painType;
    private String note;
    private LocalDateTime feedbackTime;

    /** 患者姓名(冗余展示) */
    @TableField(exist = false)
    private String patientName;
}
