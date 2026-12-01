package com.rehab.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.entity.PlanTemplate;
import com.rehab.mapper.PlanTemplateMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final PlanTemplateMapper templateMapper;

    public List<PlanTemplate> list(String category) {
        LambdaQueryWrapper<PlanTemplate> qw = new LambdaQueryWrapper<>();
        qw.eq(category != null && !category.isBlank(), PlanTemplate::getCategory, category);
        qw.orderByDesc(PlanTemplate::getId);
        return templateMapper.selectList(qw);
    }

    public PlanTemplate get(Long id) {
        return require(id);
    }

    public PlanTemplate create(PlanTemplate template) {
        templateMapper.insert(template);
        return template;
    }

    public PlanTemplate update(Long id, PlanTemplate template) {
        require(id);
        template.setId(id);
        templateMapper.updateById(template);
        return template;
    }

    public void delete(Long id) {
        require(id);
        templateMapper.deleteById(id);
    }

    public PlanTemplate require(Long id) {
        PlanTemplate t = templateMapper.selectById(id);
        if (t == null) {
            throw new BusinessException(404, "模板不存在");
        }
        return t;
    }
}
