package com.rehab.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.entity.AssessmentItem;
import com.rehab.entity.AssessmentScale;
import com.rehab.mapper.AssessmentItemMapper;
import com.rehab.mapper.AssessmentScaleMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ScaleService {

    private final AssessmentScaleMapper scaleMapper;
    private final AssessmentItemMapper itemMapper;

    public List<AssessmentScale> list() {
        return scaleMapper.selectList(new LambdaQueryWrapper<AssessmentScale>().orderByAsc(AssessmentScale::getId));
    }

    public AssessmentScale get(Long id) {
        AssessmentScale scale = require(id);
        List<AssessmentItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<AssessmentItem>().eq(AssessmentItem::getScaleId, id)
                        .orderByAsc(AssessmentItem::getSortOrder));
        scale.setItems(items);
        return scale;
    }

    public AssessmentScale create(AssessmentScale scale) {
        scaleMapper.insert(scale);
        if (scale.getItems() != null) {
            for (AssessmentItem item : scale.getItems()) {
                item.setScaleId(scale.getId());
                itemMapper.insert(item);
            }
        }
        return get(scale.getId());
    }

    public AssessmentScale update(Long id, AssessmentScale scale) {
        require(id);
        scale.setId(id);
        scaleMapper.updateById(scale);
        // 若携带条目则全量重建
        if (scale.getItems() != null) {
            itemMapper.delete(new LambdaQueryWrapper<AssessmentItem>().eq(AssessmentItem::getScaleId, id));
            for (AssessmentItem item : scale.getItems()) {
                item.setScaleId(id);
                itemMapper.insert(item);
            }
        }
        return get(id);
    }

    public void delete(Long id) {
        require(id);
        itemMapper.delete(new LambdaQueryWrapper<AssessmentItem>().eq(AssessmentItem::getScaleId, id));
        scaleMapper.deleteById(id);
    }

    public AssessmentScale require(Long id) {
        AssessmentScale scale = scaleMapper.selectById(id);
        if (scale == null) {
            throw new BusinessException(404, "量表不存在");
        }
        return scale;
    }
}
