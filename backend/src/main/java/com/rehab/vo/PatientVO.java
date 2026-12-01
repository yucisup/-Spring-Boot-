package com.rehab.vo;

import lombok.Data;

@Data
public class PatientVO {
    private Long id;
    private Long userId;
    private Long therapistId;
    private Integer age;
    private String diagnosis;
    private String medicalHistory;
    private String emergencyContact;
    private String realName;
    private String phone;
    private Integer gender;
    private String therapistName;
}
