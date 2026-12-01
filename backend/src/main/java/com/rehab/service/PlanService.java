package com.rehab.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rehab.common.BusinessException;
import com.rehab.common.UserContext;
import com.rehab.dto.PlanCreateRequest;
import com.rehab.dto.PlanDetailRequest;
import com.rehab.dto.PlanDetailSaveRequest;
import com.rehab.dto.ScheduleGenerateRequest;
import com.rehab.entity.Equipment;
import com.rehab.entity.ExerciseAction;
import com.rehab.entity.Patient;
import com.rehab.entity.PlanAdjustment;
import com.rehab.entity.PlanDetail;
import com.rehab.entity.PlanTemplate;
import com.rehab.entity.TrainingSchedule;
import com.rehab.entity.TreatmentPlan;
import com.rehab.entity.User;
import com.rehab.mapper.EquipmentMapper;
import com.rehab.mapper.ExerciseActionMapper;
import com.rehab.mapper.PatientMapper;
import com.rehab.mapper.PlanAdjustmentMapper;
import com.rehab.mapper.PlanDetailMapper;
import com.rehab.mapper.PlanTemplateMapper;
import com.rehab.mapper.TrainingScheduleMapper;
import com.rehab.mapper.TreatmentPlanMapper;
import com.rehab.mapper.UserMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanService {

    private final TreatmentPlanMapper planMapper;
    private final PlanDetailMapper detailMapper;
    private final PlanTemplateMapper templateMapper;
    private final TrainingScheduleMapper scheduleMapper;
    private final ExerciseActionMapper actionMapper;
    private final EquipmentMapper equipmentMapper;
    private final PatientMapper patientMapper;
    private final PlanAdjustmentMapper adjustmentMapper;
    private final com.rehab.mapper.UserMapper userMapper;    private final ObjectMapper objectMapper;

    // =================================================================
    // 计划主体
    // =================================================================

    @Transactional
    public TreatmentPlan create(PlanCreateRequest req) {
        requireManageRole();
        TreatmentPlan plan = new TreatmentPlan();
        plan.setPatientId(req.getPatientId());
        // 治疗师建计划时默认挂到自己名下, 保证后续可维护
        plan.setTherapistId(req.getTherapistId() != null ? req.getTherapistId()
                : (UserContext.isTherapist() ? UserContext.getUserId() : null));
        plan.setTemplateId(req.getTemplateId());
        plan.setName(req.getName());
        plan.setStage(req.getStage() == null ? 1 : req.getStage());
        plan.setStartDate(req.getStartDate());
        plan.setEndDate(req.getEndDate());
        plan.setFrequencyPerWeek(req.getFrequencyPerWeek() == null ? 5 : req.getFrequencyPerWeek());
        plan.setRemark(req.getRemark());
        plan.setStatus("ACTIVE");
        planMapper.insert(plan);

        List<PlanDetailRequest> details = req.getDetails();
        // 模板复制：模板 content 为动作明细 JSON
        if ((details == null || details.isEmpty()) && req.getTemplateId() != null) {
            details = loadTemplateDetails(req.getTemplateId());
        }
        if (details != null) {
            int i = 1;
            for (PlanDetailRequest d : details) {
                insertDetail(plan.getId(), d, i++, PlanDetail.SOURCE_THERAPIST, UserContext.getUserId());
            }
        }
        return get(plan.getId());
    }

    public List<TreatmentPlan> list(Long patientId, Long therapistId) {
        LambdaQueryWrapper<TreatmentPlan> qw = new LambdaQueryWrapper<>();
        qw.eq(patientId != null, TreatmentPlan::getPatientId, patientId);
        if (therapistId != null) {
            qw.eq(TreatmentPlan::getTherapistId, therapistId);
        } else if (UserContext.isTherapist() && UserContext.getUserId() != null) {
            // 治疗师默认只看本人负责的计划
            Long uid = UserContext.getUserId();
            List<Long> patientIds = patientMapper.selectList(new LambdaQueryWrapper<Patient>()
                    .eq(Patient::getTherapistId, uid)).stream().map(Patient::getId).toList();
            qw.and(w -> {
                w.eq(TreatmentPlan::getTherapistId, uid);
                if (!patientIds.isEmpty()) {
                    w.or().in(TreatmentPlan::getPatientId, patientIds);
                }
            });
        }
        qw.orderByDesc(TreatmentPlan::getId);
        List<TreatmentPlan> plans = planMapper.selectList(qw);
        for (TreatmentPlan p : plans) {
            enrichPlan(p);
        }
        return plans;
    }

    public TreatmentPlan get(Long id) {
        TreatmentPlan plan = requirePlan(id);
        plan.setDetails(loadDetails(plan));
        enrichPlan(plan);
        return plan;
    }

    @Transactional
    public TreatmentPlan update(Long id, PlanCreateRequest req) {
        TreatmentPlan plan = requirePlan(id);
        // 计划本身(处方)仅管理员与责任治疗师可改, 患者只能维护自己的跟练动作
        requireManage(plan);
        if (req.getName() != null) {
            plan.setName(req.getName());
        }
        if (req.getStage() != null) {
            plan.setStage(req.getStage());
        }
        if (req.getStartDate() != null) {
            plan.setStartDate(req.getStartDate());
        }
        if (req.getEndDate() != null) {
            plan.setEndDate(req.getEndDate());
        }
        if (req.getFrequencyPerWeek() != null) {
            plan.setFrequencyPerWeek(req.getFrequencyPerWeek());
        }
        if (req.getRemark() != null) {
            plan.setRemark(req.getRemark());
        }
        planMapper.updateById(plan);

        if (req.getDetails() != null && !req.getDetails().isEmpty()) {
            // 保留既有明细的来源标记(患者的自助动作不会被误标为治疗师制定)
            Map<Long, PlanDetail> oldByAction = new HashMap<>();
            for (PlanDetail old : detailMapper.selectList(
                    new LambdaQueryWrapper<PlanDetail>().eq(PlanDetail::getPlanId, id))) {
                oldByAction.put(old.getActionId(), old);
            }
            detailMapper.delete(new LambdaQueryWrapper<PlanDetail>().eq(PlanDetail::getPlanId, id));
            int i = 1;
            for (PlanDetailRequest d : req.getDetails()) {
                PlanDetail old = oldByAction.get(d.getActionId());
                String source = old == null || old.getSource() == null
                        ? PlanDetail.SOURCE_THERAPIST : old.getSource();
                Long createdBy = old == null ? UserContext.getUserId() : old.getCreatedBy();
                insertDetail(id, d, i++, source, createdBy);
            }
        }
        return get(id);
    }

    public TreatmentPlan updateStatus(Long id, String status) {
        TreatmentPlan plan = requirePlan(id);
        requireManage(plan);
        if (status == null || status.isBlank()) {
            throw new BusinessException(400, "请选择计划状态");
        }
        plan.setStatus(status);
        planMapper.updateById(plan);
        enrichPlan(plan);
        return plan;
    }

    /** 排期生成：按每周频次, 每周前 N 个训练日, 每个动作明细生成一条排期 */
    @Transactional
    public int generateSchedule(Long id, ScheduleGenerateRequest req) {
        TreatmentPlan plan = requirePlan(id);
        requireManage(plan);
        LocalDate start = req.getStartDate() != null ? req.getStartDate() : plan.getStartDate();
        LocalDate end = req.getEndDate() != null ? req.getEndDate() : plan.getEndDate();
        if (start == null || end == null || start.isAfter(end)) {
            throw new BusinessException(400, "排期起止日期不合法");
        }
        int freq = plan.getFrequencyPerWeek() == null ? 5 : Math.min(plan.getFrequencyPerWeek(), 7);
        List<PlanDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<PlanDetail>().eq(PlanDetail::getPlanId, id)
                        .orderByAsc(PlanDetail::getSortOrder));

        // 清理该计划历史排期, 重新生成
        scheduleMapper.delete(new LambdaQueryWrapper<TrainingSchedule>().eq(TrainingSchedule::getPlanId, id));

        int count = 0;
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            DayOfWeek dow = cursor.getDayOfWeek();
            int weekDay = dow.getValue(); // 1=周一 .. 7=周日
            if (weekDay <= freq) {
                for (PlanDetail d : details) {
                    TrainingSchedule s = new TrainingSchedule();
                    s.setPlanId(id);
                    s.setPlanDetailId(d.getId());
                    s.setPatientId(plan.getPatientId());
                    s.setScheduleDate(cursor);
                    s.setWeekDay(weekDay);
                    s.setRemindTime("08:00");
                    s.setStatus("PENDING");
                    scheduleMapper.insert(s);
                    count++;
                }
            }
            cursor = cursor.plusDays(1);
        }
        return count;
    }

    // =================================================================
    // 计划明细(跟练动作): 患者自助 / 治疗师 / 管理员 三方共用
    // =================================================================

    /** 查询某计划下的跟练动作明细 */
    public List<PlanDetail> listDetails(Long planId) {
        TreatmentPlan plan = requirePlan(planId);
        requireReadable(plan);
        return loadDetails(plan);
    }

    /** 新增跟练动作 (患者自助添加的动作 source=PATIENT) */
    @Transactional
    public PlanDetail addDetail(Long planId, PlanDetailSaveRequest req) {
        TreatmentPlan plan = requirePlan(planId);
        requireWritable(plan);
        if (req == null || req.getActionId() == null) {
            throw new BusinessException(400, "请选择跟练动作");
        }
        ExerciseAction action = actionMapper.selectById(req.getActionId());
        if (action == null) {
            throw new BusinessException(404, "训练动作不存在");
        }
        Long exists = detailMapper.selectCount(new LambdaQueryWrapper<PlanDetail>()
                .eq(PlanDetail::getPlanId, planId)
                .eq(PlanDetail::getActionId, req.getActionId()));
        if (exists != null && exists > 0) {
            throw new BusinessException(400, "「" + action.getName() + "」已在当前计划中, 可直接调整组数次数");
        }

        PlanDetail detail = new PlanDetail();
        detail.setPlanId(planId);
        detail.setActionId(req.getActionId());
        detail.setEquipmentId(req.getEquipmentId() != null ? req.getEquipmentId() : action.getEquipmentId());
        detail.setSets(req.getSets() == null || req.getSets() < 1 ? 1 : req.getSets());
        detail.setReps(req.getReps() == null || req.getReps() < 0 ? 1 : req.getReps());
        detail.setDurationMin(req.getDurationMin() == null || req.getDurationMin() < 0
                ? (action.getDurationMin() == null ? 0 : action.getDurationMin())
                : req.getDurationMin());
        detail.setHoldSeconds(req.getHoldSeconds() == null || req.getHoldSeconds() < 0 ? 0 : req.getHoldSeconds());
        detail.setSortOrder(req.getSortOrder() == null ? nextSortOrder(planId) : req.getSortOrder());
        detail.setRemark(req.getRemark());
        boolean self = UserContext.isPatient();
        detail.setSource(self ? PlanDetail.SOURCE_PATIENT : PlanDetail.SOURCE_THERAPIST);
        detail.setCreatedBy(UserContext.getUserId());
        detail.setCreatedAt(LocalDateTime.now());
        detailMapper.insert(detail);

        int scheduled = 0;
        if (req.getSyncSchedule() == null || Boolean.TRUE.equals(req.getSyncSchedule())) {
            scheduled = fillSchedulesForDetail(plan, detail);
        }

        enrichDetail(detail, plan);
        logAdjustment(plan,
                self ? "患者自助添加跟练动作：" + action.getName()
                        : "治疗师新增跟练动作：" + action.getName(),
                detailJson(detail, "ADD"));

        PlanDetail saved = detailMapper.selectById(detail.getId());
        log.info("计划 {} 新增跟练动作 {} (来源 {}), 补齐排期 {} 条", planId, action.getName(), detail.getSource(), scheduled);
        return enrichDetail(saved, plan);
    }

    /** 修改跟练动作 (患者仅可修改自己添加的动作) */
    @Transactional
    public PlanDetail updateDetail(Long planId, Long detailId, PlanDetailSaveRequest req) {
        TreatmentPlan plan = requirePlan(planId);
        requireWritable(plan);
        PlanDetail detail = requireDetail(planId, detailId);
        requireDetailEditable(plan, detail);

        if (req != null && req.getActionId() != null && !req.getActionId().equals(detail.getActionId())) {
            ExerciseAction target = actionMapper.selectById(req.getActionId());
            if (target == null) {
                throw new BusinessException(404, "训练动作不存在");
            }
            Long exists = detailMapper.selectCount(new LambdaQueryWrapper<PlanDetail>()
                    .eq(PlanDetail::getPlanId, planId)
                    .eq(PlanDetail::getActionId, req.getActionId())
                    .ne(PlanDetail::getId, detailId));
            if (exists != null && exists > 0) {
                throw new BusinessException(400, "「" + target.getName() + "」已在当前计划中");
            }
            detail.setActionId(req.getActionId());
        }
        if (req != null) {
            if (req.getEquipmentId() != null) {
                detail.setEquipmentId(req.getEquipmentId());
            }
            if (req.getSets() != null) {
                detail.setSets(Math.max(req.getSets(), 1));
            }
            if (req.getReps() != null) {
                detail.setReps(Math.max(req.getReps(), 0));
            }
            if (req.getDurationMin() != null) {
                detail.setDurationMin(Math.max(req.getDurationMin(), 0));
            }
            if (req.getHoldSeconds() != null) {
                detail.setHoldSeconds(Math.max(req.getHoldSeconds(), 0));
            }
            if (req.getSortOrder() != null) {
                detail.setSortOrder(req.getSortOrder());
            }
            if (req.getRemark() != null) {
                detail.setRemark(req.getRemark());
            }
        }
        detailMapper.updateById(detail);

        enrichDetail(detail, plan);
        logAdjustment(plan,
                UserContext.isPatient() ? "患者自助修改跟练动作" : "治疗师修改跟练动作",
                detailJson(detail, "UPDATE"));

        PlanDetail saved = detailMapper.selectById(detailId);
        return enrichDetail(saved, plan);
    }

    /** 删除跟练动作 (患者仅可删除自己添加的动作) */
    @Transactional
    public void deleteDetail(Long planId, Long detailId) {
        TreatmentPlan plan = requirePlan(planId);
        requireWritable(plan);
        PlanDetail detail = requireDetail(planId, detailId);
        requireDetailEditable(plan, detail);

        detailMapper.deleteById(detailId);
        // 同步清理该动作尚未完成的未来排期, 已完成的打卡记录保留
        int removed = scheduleMapper.delete(new LambdaQueryWrapper<TrainingSchedule>()
                .eq(TrainingSchedule::getPlanDetailId, detailId)
                .ge(TrainingSchedule::getScheduleDate, LocalDate.now()));
        log.info("计划 {} 删除跟练动作 {}, 同步清理排期 {} 条", planId, detailId, removed);

        enrichDetail(detail, plan);
        logAdjustment(plan,
                UserContext.isPatient() ? "患者自助删除跟练动作：" + detail.getActionName()
                        : "治疗师删除跟练动作：" + detail.getActionName(),
                detailJson(detail, "DELETE"));
    }

    // =================================================================
    // 内部工具
    // =================================================================

    private TreatmentPlan requirePlan(Long planId) {
        TreatmentPlan plan = planId == null ? null : planMapper.selectById(planId);
        if (plan == null) {
            throw new BusinessException(404, "计划不存在");
        }
        return plan;
    }

    private PlanDetail requireDetail(Long planId, Long detailId) {
        PlanDetail d = detailId == null ? null : detailMapper.selectById(detailId);
        if (d == null || !planId.equals(d.getPlanId())) {
            throw new BusinessException(404, "跟练动作不存在");
        }
        return d;
    }

    /** 只读权限: 管理员 / 责任治疗师 / 计划本人 */
    private void requireReadable(TreatmentPlan plan) {
        if (canManage(plan) || isOwnPlan(plan)) {
            return;
        }
        throw new BusinessException(403, "无权查看该计划");
    }

    /** 写权限: 管理员、责任治疗师可全量维护; 患者仅可在自己的进行中计划上自助维护 */
    private void requireWritable(TreatmentPlan plan) {
        if (canManage(plan)) {
            return;
        }
        if (isOwnPlan(plan)) {
            if ("COMPLETED".equals(plan.getStatus()) || "CANCELED".equals(plan.getStatus())) {
                throw new BusinessException(400, "计划已结束, 无法再调整跟练动作");
            }
            return;
        }
        throw new BusinessException(403, "无权操作该计划");
    }

    /** 患者只能改/删自己添加的动作, 治疗师制定的动作需由治疗师调整 */
    private void requireDetailEditable(TreatmentPlan plan, PlanDetail detail) {
        if (canManage(plan)) {
            return;
        }
        if (isOwnPlan(plan) && PlanDetail.SOURCE_PATIENT.equals(detail.getSource())) {
            return;
        }
        throw new BusinessException(403, "该动作由治疗师制定, 请联系治疗师调整");
    }

    /** 计划处方本身(名称/阶段/频次/起止日期/状态/排期): 仅管理员与责任治疗师 */
    private void requireManage(TreatmentPlan plan) {
        if (canManage(plan)) {
            return;
        }
        if (UserContext.isPatient()) {
            throw new BusinessException(403, "计划内容由治疗师维护, 如需调整请联系治疗师");
        }
        throw new BusinessException(403, "无权修改该计划");
    }

    /** 仅管理员 / 治疗师可以新建计划 */
    private void requireManageRole() {
        if (UserContext.get() == null) {
            throw new BusinessException(401, "请先登录");
        }
        if (UserContext.isAdmin() || UserContext.isTherapist()) {
            return;
        }
        throw new BusinessException(403, "患者账号无法新建计划, 请联系治疗师");
    }

    private boolean isDetailEditable(TreatmentPlan plan, PlanDetail detail) {
        try {
            requireDetailEditable(plan, detail);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    private boolean canManage(TreatmentPlan plan) {
        if (UserContext.get() == null) {
            return false;
        }
        if (UserContext.isAdmin()) {
            return true;
        }
        if (!UserContext.isTherapist()) {
            return false;
        }
        Long uid = UserContext.getUserId();
        if (uid == null) {
            return false;
        }
        if (uid.equals(plan.getTherapistId())) {
            return true;
        }
        Patient p = plan.getPatientId() == null ? null : patientMapper.selectById(plan.getPatientId());
        if (p != null && uid.equals(p.getTherapistId())) {
            return true;
        }
        // 责任治疗师与患者归属均未设置的计划: 允许治疗师认领维护, 避免出现无人可改的计划
        return plan.getTherapistId() == null && (p == null || p.getTherapistId() == null);
    }

    /** 当前登录患者是否是计划所属患者 */
    private boolean isOwnPlan(TreatmentPlan plan) {
        if (!UserContext.isPatient() || plan.getPatientId() == null) {
            return false;
        }
        Long mine = currentPatientId();
        return mine != null && mine.equals(plan.getPatientId());
    }

    /** 患者角色: 由 sys_user.id 反查 patient.id */
    private Long currentPatientId() {
        Long uid = UserContext.getUserId();
        if (uid == null) {
            return null;
        }
        Patient p = patientMapper.selectOne(new LambdaQueryWrapper<Patient>()
                .eq(Patient::getUserId, uid).last("limit 1"));
        return p == null ? null : p.getId();
    }

    private List<PlanDetail> loadDetails(TreatmentPlan plan) {
        List<PlanDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<PlanDetail>().eq(PlanDetail::getPlanId, plan.getId())
                        .orderByAsc(PlanDetail::getSortOrder).orderByAsc(PlanDetail::getId));
        for (PlanDetail d : details) {
            enrichDetail(d, plan);
        }
        return details;
    }

    /** 补齐患者/治疗师姓名, 供小程序与管理端直接展示 */
    private void enrichPlan(TreatmentPlan plan) {
        if (plan == null) {
            return;
        }
        if (plan.getPatientId() != null) {
            Patient p = patientMapper.selectById(plan.getPatientId());
            if (p != null) {
                plan.setPatientName(displayName(p.getUserId(), "患者" + p.getId()));
            }
        }
        if (plan.getTherapistId() != null) {
            plan.setTherapistName(displayName(plan.getTherapistId(), null));
        }
    }

    private String displayName(Long userId, String fallback) {
        if (userId == null) {
            return fallback;
        }
        User u = userMapper.selectById(userId);
        if (u == null) {
            return fallback;
        }
        return u.getRealName() == null || u.getRealName().isBlank() ? u.getUsername() : u.getRealName();
    }

    private PlanDetail enrichDetail(PlanDetail d, TreatmentPlan plan) {
        if (d == null) {
            return null;
        }
        if (d.getActionId() != null) {
            ExerciseAction a = actionMapper.selectById(d.getActionId());
            if (a != null) {
                d.setActionName(a.getName());
                d.setActionDescription(a.getDescription());
                d.setBodyPart(a.getBodyPart());
                d.setDifficulty(a.getDifficulty());
                d.setVideoId(a.getVideoId());
                d.setCoverUrl(a.getCoverUrl());
            }
        }
        if (d.getEquipmentId() != null) {
            Equipment e = equipmentMapper.selectById(d.getEquipmentId());
            if (e != null) {
                d.setEquipmentName(e.getName());
            }
        }
        if (d.getSource() == null || d.getSource().isBlank()) {
            d.setSource(PlanDetail.SOURCE_THERAPIST);
        }
        d.setEditable(isDetailEditable(plan, d));
        return d;
    }

    private int nextSortOrder(Long planId) {
        List<PlanDetail> list = detailMapper.selectList(new LambdaQueryWrapper<PlanDetail>()
                .eq(PlanDetail::getPlanId, planId).orderByDesc(PlanDetail::getSortOrder).last("limit 1"));
        int max = list.isEmpty() || list.get(0).getSortOrder() == null ? 0 : list.get(0).getSortOrder();
        return max + 1;
    }

    /**
     * 新增动作后补齐排期：仅当该计划已生成过排期时生效,
     * 按计划频次从今天(或计划开始日)补到今天之后的所有训练日。
     */
    private int fillSchedulesForDetail(TreatmentPlan plan, PlanDetail detail) {
        Long total = scheduleMapper.selectCount(new LambdaQueryWrapper<TrainingSchedule>()
                .eq(TrainingSchedule::getPlanId, plan.getId()));
        if (total == null || total == 0) {
            return 0;
        }
        LocalDate today = LocalDate.now();
        LocalDate start = plan.getStartDate() == null ? today : plan.getStartDate();
        if (start.isBefore(today)) {
            start = today;
        }
        LocalDate end = plan.getEndDate();
        if (end == null || start.isAfter(end)) {
            return 0;
        }
        int freq = plan.getFrequencyPerWeek() == null ? 5 : Math.min(plan.getFrequencyPerWeek(), 7);
        int count = 0;
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            int weekDay = cursor.getDayOfWeek().getValue();
            if (weekDay <= freq) {
                Long dup = scheduleMapper.selectCount(new LambdaQueryWrapper<TrainingSchedule>()
                        .eq(TrainingSchedule::getPlanDetailId, detail.getId())
                        .eq(TrainingSchedule::getScheduleDate, cursor));
                if (dup == null || dup == 0) {
                    TrainingSchedule s = new TrainingSchedule();
                    s.setPlanId(plan.getId());
                    s.setPlanDetailId(detail.getId());
                    s.setPatientId(plan.getPatientId());
                    s.setScheduleDate(cursor);
                    s.setWeekDay(weekDay);
                    s.setRemindTime("08:00");
                    s.setStatus("PENDING");
                    scheduleMapper.insert(s);
                    count++;
                }
            }
            cursor = cursor.plusDays(1);
        }
        return count;
    }

    /** 动作变更留痕, 便于管理端在「调整记录」中同步看到患者自助操作 */
    private void logAdjustment(TreatmentPlan plan, String reason, String content) {
        try {
            PlanAdjustment adjustment = new PlanAdjustment();
            adjustment.setPlanId(plan.getId());
            adjustment.setPatientId(plan.getPatientId());
            // therapist_id 记录计划的责任治疗师; 实际操作人写入 adjust_content
            adjustment.setTherapistId(plan.getTherapistId());
            adjustment.setReason(reason);
            adjustment.setAdjustContent(content);
            adjustment.setAdjustDate(LocalDateTime.now());
            adjustmentMapper.insert(adjustment);
        } catch (Exception e) {
            log.warn("记录计划调整留痕失败: {}", e.getMessage());
        }
    }

    private String detailJson(PlanDetail d, String op) {
        try {
            Map<String, Object> map = new HashMap<>();
            map.put("op", op);
            map.put("detailId", d.getId());
            map.put("actionId", d.getActionId());
            map.put("actionName", d.getActionName());
            map.put("sets", d.getSets());
            map.put("reps", d.getReps());
            map.put("durationMin", d.getDurationMin());
            map.put("holdSeconds", d.getHoldSeconds());
            map.put("source", d.getSource());
            map.put("operatorId", UserContext.getUserId());
            map.put("operatorRole", UserContext.getRole());
            return objectMapper.writeValueAsString(List.of(map));
        } catch (Exception e) {
            return "[]";
        }
    }

    private void insertDetail(Long planId, PlanDetailRequest d, int sort, String source, Long createdBy) {
        PlanDetail detail = new PlanDetail();
        detail.setPlanId(planId);
        detail.setActionId(d.getActionId());
        detail.setEquipmentId(d.getEquipmentId());
        detail.setSets(d.getSets() == null ? 1 : d.getSets());
        detail.setReps(d.getReps() == null ? 1 : d.getReps());
        detail.setDurationMin(d.getDurationMin() == null ? 0 : d.getDurationMin());
        detail.setHoldSeconds(d.getHoldSeconds() == null ? 0 : d.getHoldSeconds());
        detail.setSortOrder(d.getSortOrder() == null ? sort : d.getSortOrder());
        detail.setRemark(d.getRemark());
        detail.setSource(source == null ? PlanDetail.SOURCE_THERAPIST : source);
        detail.setCreatedBy(createdBy);
        detail.setCreatedAt(LocalDateTime.now());
        detailMapper.insert(detail);
    }

    private List<PlanDetailRequest> loadTemplateDetails(Long templateId) {
        PlanTemplate t = templateMapper.selectById(templateId);
        if (t == null || t.getContent() == null || t.getContent().isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(t.getContent(), new TypeReference<List<PlanDetailRequest>>() {
            });
        } catch (Exception e) {
            log.error("解析模板内容失败", e);
            throw new BusinessException(500, "模板内容格式错误");
        }
    }
}
