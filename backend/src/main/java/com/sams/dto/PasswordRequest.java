package com.sams.dto;

import lombok.Data;

@Data
public class PasswordRequest {

    private String oldPassword;

    private String newPassword;
}
