package com.rehab.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface StatsMapper {

    /** 某患者某日期范围内的排期完成统计：done 已完成, total 应完成 */
    @Select("SELECT " +
            "SUM(CASE WHEN status='DONE' THEN 1 ELSE 0 END) AS done, " +
            "COUNT(*) AS total " +
            "FROM training_schedule " +
            "WHERE patient_id = #{patientId} AND schedule_date BETWEEN #{start} AND #{end}")
    Map<String, Object> compliance(@Param("patientId") Long patientId,
            @Param("start") LocalDate start, @Param("end") LocalDate end);

    /** 功能改善幅度：某患者某量表 最新得分(初评/复评合并) 与 初评得分 */
    @Select("SELECT " +
            "(SELECT total_score FROM assessment_record WHERE patient_id=#{patientId} AND scale_id=#{scaleId} AND stage='INITIAL' " +
            " ORDER BY assess_date ASC, id ASC LIMIT 1) AS initialScore, " +
            "(SELECT total_score FROM ( " +
            "   SELECT total_score, assess_date FROM assessment_record WHERE patient_id=#{patientId} AND scale_id=#{scaleId} " +
            "   UNION ALL " +
            "   SELECT total_score, assess_date FROM reassessment_record WHERE patient_id=#{patientId} AND scale_id=#{scaleId} " +
            " ) t ORDER BY assess_date DESC LIMIT 1) AS latestScore")
    Map<String, Object> improvement(@Param("patientId") Long patientId, @Param("scaleId") Long scaleId);

    /** 某患者已评估过的量表 id 列表 */
    @Select("SELECT DISTINCT scale_id AS scaleId FROM ( " +
            "SELECT scale_id FROM assessment_record WHERE patient_id=#{patientId} " +
            "UNION SELECT scale_id FROM reassessment_record WHERE patient_id=#{patientId} " +
            ") t")
    List<Map<String, Object>> assessedScaleIds(@Param("patientId") Long patientId);

    /** 疼痛评分趋势 */
    @Select("SELECT pain_level AS painLevel, feedback_time AS feedbackTime " +
            "FROM pain_feedback WHERE patient_id=#{patientId} ORDER BY feedback_time ASC")
    List<Map<String, Object>> painTrend(@Param("patientId") Long patientId);

    /** 治疗师工作量：名下患者数 / 计划数 / 复评数 / 打卡数 */
    @Select("SELECT " +
            "(SELECT COUNT(*) FROM patient WHERE therapist_id=#{therapistId}) AS patientCount, " +
            "(SELECT COUNT(*) FROM treatment_plan WHERE therapist_id=#{therapistId}) AS planCount, " +
            "(SELECT COUNT(*) FROM reassessment_record WHERE therapist_id=#{therapistId}) AS reassessCount, " +
            "(SELECT COUNT(*) FROM training_check_in c JOIN patient p ON c.patient_id=p.id " +
            "  WHERE p.therapist_id=#{therapistId} AND c.created_at BETWEEN #{start} AND #{end}) AS checkInCount")
    Map<String, Object> workload(@Param("therapistId") Long therapistId,
            @Param("start") String start, @Param("end") String end);

    /** 概览统计 */
    @Select("SELECT " +
            "(SELECT COUNT(*) FROM patient) AS patientCount, " +
            "(SELECT COUNT(*) FROM sys_user WHERE role='THERAPIST') AS therapistCount, " +
            "(SELECT COUNT(*) FROM training_check_in WHERE created_at >= #{weekStart}) AS weekCheckInCount, " +
            "(SELECT COUNT(*) FROM alert WHERE is_read=0) AS pendingAlertCount")
    Map<String, Object> overview(@Param("weekStart") String weekStart);
}
