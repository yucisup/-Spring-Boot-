package com.rehab.vo;

import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String role;
    private Integer gender;
    private String avatar;
    private Integer status;
}
