package com.rehab.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rehab.common.BusinessException;
import com.rehab.dto.AnswerDto;
import com.rehab.dto.AssessmentSubmitRequest;
import com.rehab.dto.CalculateRequest;
import com.rehab.entity.AssessmentItem;
import com.rehab.entity.AssessmentRecord;
import com.rehab.entity.AssessmentScale;
import com.rehab.mapper.AssessmentItemMapper;
import com.rehab.mapper.AssessmentRecordMapper;
import com.rehab.mapper.AssessmentScaleMapper;
import com.rehab.vo.ScoreResultVO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 量表评分计算服务。
 * 评分规则：totalScore = Σ( item.selectedScore × item.scoreWeight )
 * 单选/多选条目校验选中分值必须落在量表选项的合法分值集合内。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssessmentService {

    private final AssessmentScaleMapper scaleMapper;
    private final AssessmentItemMapper itemMapper;
    private final AssessmentRecordMapper recordMapper;
    private final PatientService patientService;
    private final ObjectMapper objectMapper;

    public ScoreResultVO calculate(CalculateRequest req) {
        return computeScore(req.getScaleId(), req.getAnswers());
    }

    public AssessmentRecord submit(AssessmentSubmitRequest req) {
        ScoreResultVO score = computeScore(req.getScaleId(), req.getAnswers());
        AssessmentRecord record = new AssessmentRecord();
        record.setPatientId(req.getPatientId());
        record.setScaleId(req.getScaleId());
        record.setTherapistId(req.getTherapistId());
        record.setTotalScore(score.getTotalScore());
        record.setNote(req.getNote());
        record.setStage(req.getStage() == null ? "INITIAL" : req.getStage());
        record.setAssessDate(LocalDateTime.now());
        try {
            record.setScoreDetail(objectMapper.writeValueAsString(score.getItemScores()));
        } catch (Exception e) {
            log.warn("序列化评分明细失败", e);
            record.setScoreDetail("[]");
        }
        recordMapper.insert(record);
        return record;
    }

    public List<AssessmentRecord> list(Long patientId, Long scaleId) {
        LambdaQueryWrapper<AssessmentRecord> qw = new LambdaQueryWrapper<>();
        qw.eq(patientId != null, AssessmentRecord::getPatientId, patientId);
        qw.eq(scaleId != null, AssessmentRecord::getScaleId, scaleId);
        qw.orderByDesc(AssessmentRecord::getAssessDate);
        List<AssessmentRecord> records = recordMapper.selectList(qw);
        for (AssessmentRecord r : records) {
            enrich(r);
        }
        return records;
    }

    public AssessmentRecord get(Long id) {
        AssessmentRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(404, "评估记录不存在");
        }
        enrich(record);
        return record;
    }

    /** 补齐患者/量表姓名, 前端列表可直接展示 */
    private void enrich(AssessmentRecord record) {
        if (record == null) {
            return;
        }
        record.setPatientName(patientService.realName(record.getPatientId()));
        if (record.getScaleId() != null) {
            AssessmentScale scale = scaleMapper.selectById(record.getScaleId());
            if (scale != null) {
                record.setScaleName(scale.getName());
            }
        }
    }

    /** 核心评分计算：加载量表条目 → 校验答案 → 加权求和 */
    public ScoreResultVO computeScore(Long scaleId, List<AnswerDto> answers) {
        AssessmentScale scale = scaleMapper.selectById(scaleId);
        if (scale == null) {
            throw new BusinessException(404, "量表不存在");
        }
        List<AssessmentItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<AssessmentItem>().eq(AssessmentItem::getScaleId, scaleId)
                        .orderByAsc(AssessmentItem::getSortOrder));

        Map<Long, AnswerDto> answerMap = new HashMap<>();
        if (answers != null) {
            for (AnswerDto a : answers) {
                answerMap.put(a.getItemId(), a);
            }
        }

        BigDecimal total = BigDecimal.ZERO;
        List<ScoreResultVO.ItemScore> itemScores = new ArrayList<>();

        for (AssessmentItem item : items) {
            AnswerDto answer = answerMap.get(item.getId());
            int selected = 0;
            String text = null;
            if (answer != null) {
                selected = answer.getSelectedScore() == null ? 0 : answer.getSelectedScore();
                text = answer.getText();
            }
            // 必填校验
            if (item.getRequired() != null && item.getRequired() == 1 && answer == null
                    && !"TEXT".equals(item.getItemType())) {
                throw new BusinessException(400, "条目【" + item.getItemName() + "】未作答");
            }
            // 合法性校验：选中分值必须在选项分值集合内
            if (!"TEXT".equals(item.getItemType()) && selected != 0) {
                if (!isValidScore(item, selected)) {
                    throw new BusinessException(400, "条目【" + item.getItemName() + "】分值 " + selected + " 非法");
                }
            }
            BigDecimal weight = item.getScoreWeight() == null ? BigDecimal.ONE : item.getScoreWeight();
            BigDecimal weighted = BigDecimal.valueOf(selected).multiply(weight);
            if (!"TEXT".equals(item.getItemType())) {
                total = total.add(weighted);
            }
            ScoreResultVO.ItemScore is = new ScoreResultVO.ItemScore(item.getId(), item.getItemName(), selected, weighted);
            itemScores.add(is);
        }

        ScoreResultVO vo = new ScoreResultVO();
        vo.setTotalScore(total);
        vo.setMaxScore(scale.getMaxScore());
        vo.setItemScores(itemScores);
        return vo;
    }

    private boolean isValidScore(AssessmentItem item, int selected) {
        try {
            List<Option> options = objectMapper.readValue(item.getOptions(), new TypeReference<List<Option>>() {
            });
            if (options == null) {
                return true;
            }
            for (Option o : options) {
                if (o.getScore() != null && o.getScore() == selected) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    /** 量表选项内部模型 */
    public static class Option {
        private String label;
        private Integer score;

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public Integer getScore() {
            return score;
        }

        public void setScore(Integer score) {
            this.score = score;
        }
    }
}
