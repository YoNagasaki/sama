package com.sams.controller;

import com.sams.common.Result;
import com.sams.dto.LoginRequest;
import com.sams.dto.LoginResponse;
import com.sams.dto.PasswordRequest;
import com.sams.dto.ProfileRequest;
import com.sams.dto.RegisterRequest;
import com.sams.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：登录、注册、退出、修改密码、个人信息。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.ok();
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody PasswordRequest request) {
        authService.changePassword(request);
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<LoginResponse> me() {
        return Result.ok(authService.currentUser());
    }

    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody ProfileRequest request) {
        authService.updateProfile(request);
        return Result.ok();
    }
}
