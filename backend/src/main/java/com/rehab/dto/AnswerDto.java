package com.rehab.dto;

import lombok.Data;

/** 量表作答条目 */
@Data
public class AnswerDto {
    private Long itemId;
    /** 用户选中的分值（单选取选中项 score） */
    private Integer selectedScore;
    /** 附加文本（TEXT 类型条目） */
    private String text;
}
