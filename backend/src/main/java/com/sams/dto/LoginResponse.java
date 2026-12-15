package com.sams.dto;

import lombok.Data;

@Data
public class LoginResponse {

    private String token;

    private Integer userId;

    private String userNum;

    private String userName;

    private Integer roleId;

    private String roleName;

    private String phone;
}
