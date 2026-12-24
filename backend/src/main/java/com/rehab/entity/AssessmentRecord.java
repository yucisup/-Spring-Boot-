package com.rehab.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("assessment_record")
public class AssessmentRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long scaleId;
    private Long therapistId;
    private BigDecimal totalScore;
    private String scoreDetail;
    private String note;
    private String stage;
    private LocalDateTime assessDate;
    private LocalDateTime createdAt;

    /** 患者姓名(冗余展示) */
    @TableField(exist = false)
    private String patientName;
    /** 量表名称(冗余展示) */
    @TableField(exist = false)
    private String scaleName;
}
