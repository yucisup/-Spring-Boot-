package com.rehab.dto;

import lombok.Data;

/**
 * 计划明细(跟练动作)新增 / 修改请求。
 * 新增时 actionId 必填; 修改时字段为 null 表示保持原值。
 */
@Data
public class PlanDetailSaveRequest {
    private Long actionId;
    private Long equipmentId;
    private Integer sets;
    private Integer reps;
    private Integer durationMin;
    private Integer holdSeconds;
    private Integer sortOrder;
    private String remark;
    /** 是否同步补齐训练排期 (默认 true, 仅当计划已生成过排期时生效) */
    private Boolean syncSchedule;
}
