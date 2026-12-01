package com.rehab.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("treatment_plan")
public class TreatmentPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long therapistId;
    private Long templateId;
    private String name;
    private Integer stage;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer frequencyPerWeek;
    private String remark;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private java.util.List<PlanDetail> details;

    /** 患者姓名(冗余展示, 小程序/管理端免二次查询) */
    @TableField(exist = false)
    private String patientName;

    /** 责任治疗师姓名 */
    @TableField(exist = false)
    private String therapistName;
}
