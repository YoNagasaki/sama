package com.sams.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.sams.common.PageResult;
import com.sams.entity.Course;

import java.util.List;

public interface CourseService extends IService<Course> {

    PageResult<Course> pageCourses(long page, long size, String courseName, String teacher);

    List<Course> listAll();

    List<Course> listByTeacher(String teacherName);

    void createCourse(Course course);

    void updateCourse(Course course);

    void deleteCourse(Integer id);
}
