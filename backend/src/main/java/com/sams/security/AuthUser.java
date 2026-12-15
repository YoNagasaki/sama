package com.sams.security;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 当前登录用户信息（从 JWT 中解析）。
 */
@Data
@AllArgsConstructor
public class AuthUser {

    private Integer userId;

    private String userNum;

    private String userName;

    private Integer roleId;
}
