package com.rehab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rehab.common.BusinessException;
import com.rehab.dto.AnswerDto;
import com.rehab.dto.CalculateRequest;
import com.rehab.entity.AssessmentItem;
import com.rehab.entity.AssessmentScale;
import com.rehab.mapper.AssessmentItemMapper;
import com.rehab.mapper.AssessmentRecordMapper;
import com.rehab.mapper.AssessmentScaleMapper;
import com.rehab.service.AssessmentService;
import com.rehab.service.PatientService;
import com.rehab.vo.ScoreResultVO;

/**
 * 量表评分计算单元测试（核心业务规则）。
 */
class AssessmentServiceTest {

    private AssessmentService service;
    private AssessmentScaleMapper scaleMapper;

    @BeforeEach
    void setUp() {
        scaleMapper = mock(AssessmentScaleMapper.class);
        AssessmentItemMapper itemMapper = mock(AssessmentItemMapper.class);
        AssessmentRecordMapper recordMapper = mock(AssessmentRecordMapper.class);

        AssessmentScale scale = new AssessmentScale();
        scale.setId(100L);
        scale.setName("测试量表");
        scale.setMaxScore(30);
        when(scaleMapper.selectById(100L)).thenReturn(scale);

        List<AssessmentItem> items = List.of(
                buildItem(1L, 100L, "进食", "SINGLE", "1",
                        "[{\"label\":\"独立\",\"score\":10},{\"label\":\"帮助\",\"score\":5},{\"label\":\"依赖\",\"score\":0}]"),
                buildItem(2L, 100L, "穿衣", "SINGLE", "2",
                        "[{\"label\":\"独立\",\"score\":20},{\"label\":\"帮助\",\"score\":10},{\"label\":\"依赖\",\"score\":0}]"));
        when(itemMapper.selectList(any(Wrapper.class))).thenReturn(items);

        service = new AssessmentService(scaleMapper, itemMapper, recordMapper, mock(PatientService.class),
                new ObjectMapper());
    }

    private AssessmentItem buildItem(Long id, Long scaleId, String name, String type, String weight, String options) {
        AssessmentItem item = new AssessmentItem();
        item.setId(id);
        item.setScaleId(scaleId);
        item.setItemName(name);
        item.setItemType(type);
        item.setScoreWeight(new BigDecimal(weight));
        item.setOptions(options);
        item.setSortOrder(id.intValue());
        item.setRequired(1);
        return item;
    }

    @Test
    void testComputeScore_correct() {
        CalculateRequest req = new CalculateRequest();
        req.setScaleId(100L);
        AnswerDto a1 = new AnswerDto();
        a1.setItemId(1L);
        a1.setSelectedScore(10);
        AnswerDto a2 = new AnswerDto();
        a2.setItemId(2L);
        a2.setSelectedScore(20);
        req.setAnswers(List.of(a1, a2));

        ScoreResultVO vo = service.calculate(req);
        // 10×1 + 20×2 = 50
        assertEquals(0, vo.getTotalScore().compareTo(new BigDecimal("50")));
        assertEquals(2, vo.getItemScores().size());
    }

    @Test
    void testComputeScore_weighted() {
        CalculateRequest req = new CalculateRequest();
        req.setScaleId(100L);
        AnswerDto a1 = new AnswerDto();
        a1.setItemId(1L);
        a1.setSelectedScore(5);
        AnswerDto a2 = new AnswerDto();
        a2.setItemId(2L);
        a2.setSelectedScore(10);
        req.setAnswers(List.of(a1, a2));
        ScoreResultVO vo = service.calculate(req);
        // 5×1 + 10×2 = 25
        assertEquals(0, vo.getTotalScore().compareTo(new BigDecimal("25")));
    }

    @Test
    void testComputeScore_invalidScore_throws() {
        CalculateRequest req = new CalculateRequest();
        req.setScaleId(100L);
        AnswerDto a1 = new AnswerDto();
        a1.setItemId(1L);
        a1.setSelectedScore(7); // 非法分值
        req.setAnswers(List.of(a1));
        assertThrows(BusinessException.class, () -> service.calculate(req));
    }

    @Test
    void testComputeScore_requiredMissing_throws() {
        CalculateRequest req = new CalculateRequest();
        req.setScaleId(100L);
        // 两个必填条目均未作答
        req.setAnswers(List.of());
        assertThrows(BusinessException.class, () -> service.calculate(req));
    }
}
