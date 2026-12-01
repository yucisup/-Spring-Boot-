package com.rehab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("assessment_item")
public class AssessmentItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scaleId;
    private String itemName;
    private String itemType;
    private String options;
    private java.math.BigDecimal scoreWeight;
    private Integer sortOrder;
    private Integer required;
}
