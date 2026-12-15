package com.sams.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.sams.common.PageResult;
import com.sams.entity.Teacher;

import java.util.List;

public interface TeacherService extends IService<Teacher> {

    PageResult<Teacher> pageTeachers(long page, long size, String name, String teaCourse, String teaNum);

    List<Teacher> listAll();

    Teacher getByTeaNum(String teaNum);

    void createTeacher(Teacher teacher);

    void updateTeacher(Teacher teacher);

    void deleteTeacher(Integer id);

    Teacher getMyProfile();

    void updateMyProfile(Teacher teacher);
}
