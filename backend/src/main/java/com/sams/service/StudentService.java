package com.sams.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.sams.common.PageResult;
import com.sams.entity.Student;

import java.util.List;

public interface StudentService extends IService<Student> {

    PageResult<Student> pageStudents(long page, long size, String stuNum, String name,
                                     String className, String major);

    List<Student> listAll();

    List<String> listClasses();

    Student getByStuNum(String stuNum);

    void createStudent(Student student);

    void updateStudent(Student student);

    void deleteStudent(Integer id);

    Student getMyProfile();

    void updateMyProfile(Student student);
}
