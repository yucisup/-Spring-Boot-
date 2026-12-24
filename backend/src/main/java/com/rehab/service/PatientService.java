package com.rehab.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rehab.common.BusinessException;
import com.rehab.common.ResultCode;
import com.rehab.common.UserContext;
import com.rehab.entity.Patient;
import com.rehab.entity.User;
import com.rehab.mapper.PatientMapper;
import com.rehab.mapper.UserMapper;
import com.rehab.vo.PatientVO;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientMapper patientMapper;
    private final UserMapper userMapper;

    public List<PatientVO> list() {
        LambdaQueryWrapper<Patient> qw = new LambdaQueryWrapper<>();
        // 治疗师只看名下患者
        if (UserContext.isTherapist()) {
            qw.eq(Patient::getTherapistId, UserContext.getUserId());
        } else if (UserContext.isPatient()) {
            qw.eq(Patient::getUserId, UserContext.getUserId());
        }
        qw.orderByDesc(Patient::getId);
        return patientMapper.selectList(qw).stream().map(this::toVO).toList();
    }

    public PatientVO get(Long id) {
        return toVO(require(id));
    }

    public PatientVO create(Patient patient) {
        patientMapper.insert(patient);
        return toVO(patient);
    }

    public PatientVO update(Long id, Patient patient) {
        Patient db = require(id);
        if (patient.getTherapistId() != null) {
            db.setTherapistId(patient.getTherapistId());
        }
        if (patient.getAge() != null) {
            db.setAge(patient.getAge());
        }
        if (patient.getDiagnosis() != null) {
            db.setDiagnosis(patient.getDiagnosis());
        }
        if (patient.getMedicalHistory() != null) {
            db.setMedicalHistory(patient.getMedicalHistory());
        }
        if (patient.getEmergencyContact() != null) {
            db.setEmergencyContact(patient.getEmergencyContact());
        }
        patientMapper.updateById(db);
        return toVO(db);
    }

    public Patient require(Long id) {
        Patient p = patientMapper.selectById(id);
        if (p == null) {
            throw new BusinessException(404, "患者不存在");
        }
        return p;
    }

    /**
     * 校验当前用户是否有权访问该患者数据:
     * 患者仅本人 / 治疗师仅名下患者 / 管理员全部。
     */
    public void assertCanAccess(Long patientId) {
        if (patientId == null) {
            throw new BusinessException(400, "患者不能为空");
        }
        if (UserContext.isAdmin()) {
            return;
        }
        Patient p = require(patientId);
        if (UserContext.isPatient()) {
            if (p.getUserId() == null || !p.getUserId().equals(UserContext.getUserId())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该患者数据");
            }
            return;
        }
        if (UserContext.isTherapist()) {
            if (p.getTherapistId() == null || !p.getTherapistId().equals(UserContext.getUserId())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该患者数据");
            }
            return;
        }
        throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该患者数据");
    }

    /** 获取患者真实姓名（预警文案等使用） */
    public String realName(Long patientId) {
        Patient p = patientMapper.selectById(patientId);
        if (p == null || p.getUserId() == null) {
            return "ID" + patientId;
        }
        User u = userMapper.selectById(p.getUserId());
        return u == null || u.getRealName() == null ? u.getUsername() : u.getRealName();
    }

    private PatientVO toVO(Patient p) {
        PatientVO vo = new PatientVO();
        vo.setId(p.getId());
        vo.setUserId(p.getUserId());
        vo.setTherapistId(p.getTherapistId());
        vo.setAge(p.getAge());
        vo.setDiagnosis(p.getDiagnosis());
        vo.setMedicalHistory(p.getMedicalHistory());
        vo.setEmergencyContact(p.getEmergencyContact());

        User u = p.getUserId() == null ? null : userMapper.selectById(p.getUserId());
        if (u != null) {
            vo.setRealName(u.getRealName());
            vo.setPhone(u.getPhone());
            vo.setGender(u.getGender());
        }
        User t = p.getTherapistId() == null ? null : userMapper.selectById(p.getTherapistId());
        if (t != null) {
            vo.setTherapistName(Objects.toString(t.getRealName(), t.getUsername()));
        }
        return vo;
    }
}
