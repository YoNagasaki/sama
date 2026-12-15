package com.sams.dto;

import lombok.Data;

@Data
public class RegisterRequest {

    private String stuNum;

    private String stuName;

    private String phone;

    private String stuClass;

    private String major;

    private String password;

    private String confirmPassword;
}
