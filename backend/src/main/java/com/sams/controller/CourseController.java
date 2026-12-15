package com.sams.controller;

import com.sams.common.PageResult;
import com.sams.common.Result;
import com.sams.entity.Course;
import com.sams.security.RequireRole;
import com.sams.service.CourseService;
import com.sams.service.CurrentUserHelper;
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
 * 课程管理接口。
 */
@RestController
@RequestMapping("/api/course")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    private final CurrentUserHelper currentUserHelper;

    @GetMapping("/page")
    @RequireRole({1, 2})
    public Result<PageResult<Course>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String courseName,
                                           @RequestParam(required = false) String teacher) {
        return Result.ok(courseService.pageCourses(page, size, courseName, teacher));
    }

    @GetMapping("/list")
    @RequireRole({1, 2})
    public Result<List<Course>> list() {
        return Result.ok(courseService.listAll());
    }

    @GetMapping("/my")
    @RequireRole({1})
    public Result<List<Course>> my() {
        return Result.ok(courseService.listByTeacher(currentUserHelper.teacherNameOrThrow()));
    }

    @PostMapping
    @RequireRole({2})
    public Result<Void> create(@RequestBody Course course) {
        courseService.createCourse(course);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @RequireRole({2})
    public Result<Void> update(@PathVariable Integer id, @RequestBody Course course) {
        course.setCourseId(id);
        courseService.updateCourse(course);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({2})
    public Result<Void> delete(@PathVariable Integer id) {
        courseService.deleteCourse(id);
        return Result.ok();
    }
}
