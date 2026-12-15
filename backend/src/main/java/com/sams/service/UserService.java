package com.sams.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.sams.common.PageResult;
import com.sams.entity.Role;
import com.sams.entity.User;

import java.util.List;

public interface UserService extends IService<User> {

    PageResult<User> pageUsers(long page, long size, String keyword, Integer roleId, Integer status);

    void createUser(User user, String password);

    void updateUser(Integer id, User user, String password);

    void deleteUser(Integer id);

    void resetPassword(Integer id);

    List<Role> listRoles();
}
