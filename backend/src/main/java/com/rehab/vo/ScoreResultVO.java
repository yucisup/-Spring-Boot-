package com.rehab.vo;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
public class ScoreResultVO {
    private BigDecimal totalScore;
    private Integer maxScore;
    private List<ItemScore> itemScores;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemScore {
        private Long itemId;
        private String itemName;
        private Integer selectedScore;
        private BigDecimal weightedScore;
    }
}
