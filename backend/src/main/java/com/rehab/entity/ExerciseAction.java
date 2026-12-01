package com.rehab.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("exercise_action")
public class ExerciseAction {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
    private String bodyPart;
    private Integer difficulty;
    private Integer durationMin;
    private Long equipmentId;
    private Long videoId;
    private String coverUrl;
    private Integer status;
    private LocalDateTime createdAt;
}
