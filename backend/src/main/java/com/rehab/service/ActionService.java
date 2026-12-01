package com.rehab.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.entity.ExerciseAction;
import com.rehab.mapper.ExerciseActionMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ActionService {

    private final ExerciseActionMapper actionMapper;

    public List<ExerciseAction> list() {
        return actionMapper.selectList(new LambdaQueryWrapper<ExerciseAction>().orderByAsc(ExerciseAction::getId));
    }

    public ExerciseAction get(Long id) {
        return require(id);
    }

    public ExerciseAction create(ExerciseAction action) {
        actionMapper.insert(action);
        return action;
    }

    public ExerciseAction update(Long id, ExerciseAction action) {
        require(id);
        action.setId(id);
        actionMapper.updateById(action);
        return action;
    }

    public void delete(Long id) {
        require(id);
        actionMapper.deleteById(id);
    }

    public ExerciseAction require(Long id) {
        ExerciseAction a = actionMapper.selectById(id);
        if (a == null) {
            throw new BusinessException(404, "动作不存在");
        }
        return a;
    }
}
