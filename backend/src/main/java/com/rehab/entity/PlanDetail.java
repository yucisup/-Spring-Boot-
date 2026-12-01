package com.rehab.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("plan_detail")
public class PlanDetail {

    /** 来源: 治疗师制定 */
    public static final String SOURCE_THERAPIST = "THERAPIST";
    /** 来源: 患者自助添加 */
    public static final String SOURCE_PATIENT = "PATIENT";

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long actionId;
    private Long equipmentId;
    private Integer sets;
    private Integer reps;
    private Integer durationMin;
    private Integer holdSeconds;
    private Integer sortOrder;
    private String remark;
    /** 来源 THERAPIST / PATIENT */
    private String source;
    /** 添加人 sys_user.id */
    private Long createdBy;
    private LocalDateTime createdAt;

    @TableField(exist = false)
    private String actionName;
    @TableField(exist = false)
    private String equipmentName;
    /** 动作要领(冗余展示, 便于小程序端不额外请求) */
    @TableField(exist = false)
    private String actionDescription;
    @TableField(exist = false)
    private String bodyPart;
    @TableField(exist = false)
    private Integer difficulty;
    @TableField(exist = false)
    private Long videoId;
    @TableField(exist = false)
    private String coverUrl;
    /** 当前登录人是否可编辑该明细(患者仅可改自己添加的动作) */
    @TableField(exist = false)
    private Boolean editable;
}
