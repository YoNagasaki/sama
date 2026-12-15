package com.sams.controller;

import com.sams.common.PageResult;
import com.sams.common.Result;
import com.sams.entity.Role;
import com.sams.entity.User;
import com.sams.security.RequireRole;
import com.sams.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理接口（仅管理员）。
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@RequireRole({2})
public class UserController {

    private final UserService userService;

    @GetMapping("/page")
    public Result<PageResult<User>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer roleId,
                                         @RequestParam(required = false) Integer status) {
        return Result.ok(userService.pageUsers(page, size, keyword, roleId, status));
    }

    @PostMapping
    public Result<Void> create(@RequestBody User user) {
        String password = user.getPassword();
        user.setPassword(null);
        userService.createUser(user, password);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody User user) {
        String password = user.getPassword();
        user.setPassword(null);
        userService.updateUser(id, user, password);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        userService.deleteUser(id);
        return Result.ok();
    }

    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Integer id) {
        userService.resetPassword(id);
        return Result.ok();
    }

    @GetMapping("/roles")
    public Result<List<Role>> roles() {
        return Result.ok(userService.listRoles());
    }
}
