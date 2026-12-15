package com.sams.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sams.common.BusinessException;
import com.sams.entity.Teacher;
import com.sams.mapper.TeacherMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 当前登录用户相关的辅助查询。
 */
@Component
@RequiredArgsConstructor
public class CurrentUserHelper {

    private final TeacherMapper teacherMapper;

    public String teacherNameOrThrow() {
        String name = teacherNameOrNull();
        if (name == null) {
            throw new BusinessException("未找到当前教师的档案，请联系管理员维护教师信息");
        }
        return name;
    }

    public String teacherNameOrNull() {
        AuthUser current = UserContext.get();
        if (current == null) {
            return null;
        }
        Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getTeaNum, current.getUserNum())
                .last("limit 1"));
        return teacher == null ? null : teacher.getTeaName();
    }
}
