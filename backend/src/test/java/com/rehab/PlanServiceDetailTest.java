package com.rehab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rehab.common.BusinessException;
import com.rehab.common.CurrentUser;
import com.rehab.common.UserContext;
import com.rehab.dto.PlanCreateRequest;
import com.rehab.dto.PlanDetailSaveRequest;
import com.rehab.dto.ScheduleGenerateRequest;
import com.rehab.entity.Equipment;
import com.rehab.entity.ExerciseAction;
import com.rehab.entity.Patient;
import com.rehab.entity.PlanAdjustment;
import com.rehab.entity.PlanDetail;
import com.rehab.entity.TreatmentPlan;
import com.rehab.mapper.EquipmentMapper;
import com.rehab.mapper.ExerciseActionMapper;
import com.rehab.mapper.PatientMapper;
import com.rehab.mapper.PlanAdjustmentMapper;
import com.rehab.mapper.PlanDetailMapper;
import com.rehab.mapper.PlanTemplateMapper;
import com.rehab.mapper.TrainingScheduleMapper;
import com.rehab.mapper.TreatmentPlanMapper;
import com.rehab.mapper.UserMapper;
import com.rehab.service.PlanService;

/**
 * 患者自助跟练动作 与 管理端同步维护 的权限/来源标记测试。
 */
class PlanServiceDetailTest {

    private static final Long PATIENT_USER_ID = 4L;   // patient01 -> patient.id = 1
    private static final Long THERAPIST_USER_ID = 2L; // therapist01 -> 名下患者 1
    private static final Long PATIENT_ROW_ID = 1L;

    private TreatmentPlanMapper planMapper;
    private PlanDetailMapper detailMapper;
    private TrainingScheduleMapper scheduleMapper;
    private ExerciseActionMapper actionMapper;
    private EquipmentMapper equipmentMapper;
    private PatientMapper patientMapper;
    private PlanAdjustmentMapper adjustmentMapper;
    private PlanService planService;

    @BeforeEach
    void setUp() {
        planMapper = mock(TreatmentPlanMapper.class);
        detailMapper = mock(PlanDetailMapper.class);
        scheduleMapper = mock(TrainingScheduleMapper.class);
        actionMapper = mock(ExerciseActionMapper.class);
        equipmentMapper = mock(EquipmentMapper.class);
        patientMapper = mock(PatientMapper.class);
        adjustmentMapper = mock(PlanAdjustmentMapper.class);
        planService = new PlanService(planMapper, detailMapper, mock(PlanTemplateMapper.class), scheduleMapper,
                actionMapper, equipmentMapper, patientMapper, adjustmentMapper, mock(UserMapper.class),
                new ObjectMapper());

        // 计划 1 属于患者 1, 责任治疗师为 therapist01
        when(planMapper.selectById(1L)).thenReturn(plan(1L, PATIENT_ROW_ID, THERAPIST_USER_ID, "ACTIVE"));

        Patient patient = new Patient();
        patient.setId(PATIENT_ROW_ID);
        patient.setUserId(PATIENT_USER_ID);
        patient.setTherapistId(THERAPIST_USER_ID);
        when(patientMapper.selectOne(any())).thenReturn(patient);
        when(patientMapper.selectById(PATIENT_ROW_ID)).thenReturn(patient);

        ExerciseAction action = new ExerciseAction();
        action.setId(4L);
        action.setName("弹力带划船");
        action.setDurationMin(15);
        action.setEquipmentId(1L);
        when(actionMapper.selectById(4L)).thenReturn(action);

        Equipment equipment = new Equipment();
        equipment.setId(1L);
        equipment.setName("弹力带");
        when(equipmentMapper.selectById(1L)).thenReturn(equipment);

        when(detailMapper.selectCount(any())).thenReturn(0L);
        when(scheduleMapper.selectCount(any())).thenReturn(0L);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private static TreatmentPlan plan(Long id, Long patientId, Long therapistId, String status) {
        TreatmentPlan p = new TreatmentPlan();
        p.setId(id);
        p.setPatientId(patientId);
        p.setTherapistId(therapistId);
        p.setStatus(status);
        p.setStartDate(LocalDate.now().minusDays(3));
        p.setEndDate(LocalDate.now().plusDays(10));
        p.setFrequencyPerWeek(5);
        return p;
    }

    private static PlanDetail detail(Long id, Long planId, Long actionId, String source) {
        PlanDetail d = new PlanDetail();
        d.setId(id);
        d.setPlanId(planId);
        d.setActionId(actionId);
        d.setSource(source);
        d.setSets(3);
        d.setReps(10);
        return d;
    }

    private void loginAs(Long userId, String role) {
        UserContext.set(new CurrentUser(userId, "u" + userId, role));
    }

    @Test
    void patientAddDetail_marksSourcePatient() {
        loginAs(PATIENT_USER_ID, "PATIENT");
        PlanDetailSaveRequest req = new PlanDetailSaveRequest();
        req.setActionId(4L);
        req.setSets(3);
        req.setReps(12);
        req.setSyncSchedule(false);

        planService.addDetail(1L, req);

        ArgumentCaptor<PlanDetail> captor = ArgumentCaptor.forClass(PlanDetail.class);
        verify(detailMapper).insert(captor.capture());
        PlanDetail saved = captor.getValue();
        assertEquals(PlanDetail.SOURCE_PATIENT, saved.getSource());
        assertEquals(PATIENT_USER_ID, saved.getCreatedBy());
        assertEquals(Long.valueOf(4L), saved.getActionId());
        // 未指定器械时沿用动作库默认器械
        assertEquals(Long.valueOf(1L), saved.getEquipmentId());
        // 操作留痕
        verify(adjustmentMapper).insert(any(PlanAdjustment.class));
    }

    @Test
    void therapistAddDetail_marksSourceTherapist() {
        loginAs(THERAPIST_USER_ID, "THERAPIST");
        PlanDetailSaveRequest req = new PlanDetailSaveRequest();
        req.setActionId(4L);
        req.setSyncSchedule(false);

        planService.addDetail(1L, req);

        ArgumentCaptor<PlanDetail> captor = ArgumentCaptor.forClass(PlanDetail.class);
        verify(detailMapper).insert(captor.capture());
        assertEquals(PlanDetail.SOURCE_THERAPIST, captor.getValue().getSource());
    }

    @Test
    void patientCannotModifyTherapistDetail() {
        loginAs(PATIENT_USER_ID, "PATIENT");
        when(detailMapper.selectById(1L)).thenReturn(detail(1L, 1L, 2L, PlanDetail.SOURCE_THERAPIST));

        PlanDetailSaveRequest req = new PlanDetailSaveRequest();
        req.setSets(9);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.updateDetail(1L, 1L, req));
        assertEquals(403, ex.getCode());
        verify(detailMapper, never()).updateById(any(PlanDetail.class));
    }

    @Test
    void patientCanModifyOwnDetail() {
        loginAs(PATIENT_USER_ID, "PATIENT");
        when(detailMapper.selectById(any())).thenReturn(detail(7L, 1L, 4L, PlanDetail.SOURCE_PATIENT));

        PlanDetailSaveRequest req = new PlanDetailSaveRequest();
        req.setSets(5);
        req.setReps(20);

        PlanDetail result = planService.updateDetail(1L, 7L, req);

        assertNotNull(result);
        assertEquals(Integer.valueOf(5), result.getSets());
        assertEquals(Integer.valueOf(20), result.getReps());
        assertEquals("弹力带划船", result.getActionName());
        // 修改不改变来源标记, 患者仍可继续维护
        assertEquals(PlanDetail.SOURCE_PATIENT, result.getSource());
    }

    @Test
    void patientCannotTouchOthersPlan() {
        loginAs(PATIENT_USER_ID, "PATIENT");
        when(planMapper.selectById(2L)).thenReturn(plan(2L, 2L, 3L, "ACTIVE"));
        when(detailMapper.selectById(4L)).thenReturn(detail(4L, 2L, 2L, PlanDetail.SOURCE_PATIENT));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.deleteDetail(2L, 4L));
        assertEquals(403, ex.getCode());
        verify(detailMapper, never()).deleteById(anyLong());
    }

    @Test
    void patientCannotAdjustFinishedPlan() {
        loginAs(PATIENT_USER_ID, "PATIENT");
        when(planMapper.selectById(1L)).thenReturn(plan(1L, PATIENT_ROW_ID, THERAPIST_USER_ID, "COMPLETED"));

        PlanDetailSaveRequest req = new PlanDetailSaveRequest();
        req.setActionId(4L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.addDetail(1L, req));
        assertEquals(400, ex.getCode());
    }

    @Test
    void adminCanDeletePatientSelfDetail() {
        loginAs(1L, "ADMIN");
        when(detailMapper.selectById(7L)).thenReturn(detail(7L, 1L, 4L, PlanDetail.SOURCE_PATIENT));

        planService.deleteDetail(1L, 7L);

        verify(detailMapper).deleteById(7L);
        verify(scheduleMapper).delete(any());
        verify(adjustmentMapper).insert(any(PlanAdjustment.class));
    }

    @Test
    void listDetails_marksEditableFlags() {
        loginAs(PATIENT_USER_ID, "PATIENT");
        when(detailMapper.selectList(any())).thenReturn(List.of(
                detail(1L, 1L, 2L, PlanDetail.SOURCE_THERAPIST),
                detail(7L, 1L, 4L, PlanDetail.SOURCE_PATIENT)));

        List<PlanDetail> details = planService.listDetails(1L);

        assertEquals(2, details.size());
        assertEquals(Boolean.FALSE, details.get(0).getEditable());
        assertEquals(Boolean.TRUE, details.get(1).getEditable());
    }

    // ============ 计划本体(处方)修改权限 ============

    @Test
    void therapistCanUpdateOwnPlan() {
        loginAs(THERAPIST_USER_ID, "THERAPIST");
        when(detailMapper.selectList(any())).thenReturn(List.of());

        PlanCreateRequest req = new PlanCreateRequest();
        req.setName("张患者-下肢康复-第二阶段");
        req.setStage(2);
        req.setFrequencyPerWeek(4);
        req.setEndDate(LocalDate.now().plusDays(30));

        TreatmentPlan result = planService.update(1L, req);

        verify(planMapper).updateById(any(TreatmentPlan.class));
        assertEquals("张患者-下肢康复-第二阶段", result.getName());
        assertEquals(Integer.valueOf(2), result.getStage());
        assertEquals(Integer.valueOf(4), result.getFrequencyPerWeek());
    }

    @Test
    void patientCannotUpdatePlanInfo() {
        loginAs(PATIENT_USER_ID, "PATIENT");

        PlanCreateRequest req = new PlanCreateRequest();
        req.setName("患者自己改的计划");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.update(1L, req));
        assertEquals(403, ex.getCode());
        verify(planMapper, never()).updateById(any(TreatmentPlan.class));
    }

    @Test
    void otherTherapistCannotUpdatePlan() {
        loginAs(3L, "THERAPIST"); // 计划 1 的责任治疗师是 therapist01(user 2)

        PlanCreateRequest req = new PlanCreateRequest();
        req.setName("越权改名");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> planService.update(1L, req));
        assertEquals(403, ex.getCode());
    }

    @Test
    void patientCannotChangePlanStatusOrSchedule() {
        loginAs(PATIENT_USER_ID, "PATIENT");

        assertEquals(403, assertThrows(BusinessException.class,
                () -> planService.updateStatus(1L, "COMPLETED")).getCode());
        assertEquals(403, assertThrows(BusinessException.class,
                () -> planService.generateSchedule(1L, new ScheduleGenerateRequest())).getCode());
    }

    @Test
    void patientCannotCreatePlan() {
        loginAs(PATIENT_USER_ID, "PATIENT");

        PlanCreateRequest req = new PlanCreateRequest();
        req.setPatientId(PATIENT_ROW_ID);
        req.setName("自建计划");

        assertEquals(403, assertThrows(BusinessException.class,
                () -> planService.create(req)).getCode());
    }
}
