package com.rehab.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.entity.Equipment;
import com.rehab.mapper.EquipmentMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EquipmentService {

    private final EquipmentMapper equipmentMapper;

    public List<Equipment> list() {
        return equipmentMapper.selectList(new LambdaQueryWrapper<Equipment>().orderByAsc(Equipment::getId));
    }

    public Equipment get(Long id) {
        return require(id);
    }

    public Equipment create(Equipment equipment) {
        equipmentMapper.insert(equipment);
        return equipment;
    }

    public Equipment update(Long id, Equipment equipment) {
        require(id);
        equipment.setId(id);
        equipmentMapper.updateById(equipment);
        return equipment;
    }

    public void delete(Long id) {
        require(id);
        equipmentMapper.deleteById(id);
    }

    public Equipment require(Long id) {
        Equipment e = equipmentMapper.selectById(id);
        if (e == null) {
            throw new BusinessException(404, "器械不存在");
        }
        return e;
    }
}
