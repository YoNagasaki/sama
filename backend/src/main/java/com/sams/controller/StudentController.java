package com.sams.controller;

import com.sams.common.PageResult;
import com.sams.common.Result;
import com.sams.entity.Student;
import com.sams.security.RequireRole;
import com.sams.service.StudentService;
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
 * 学生管理接口。
 */
@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @GetMapping("/page")
    @RequireRole({2})
    public Result<PageResult<Student>> page(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String stuNum,
                                            @RequestParam(required = false) String name,
                                            @RequestParam(required = false) String className,
                                            @RequestParam(required = false) String major) {
        return Result.ok(studentService.pageStudents(page, size, stuNum, name, className, major));
    }

    @GetMapping("/list")
    @RequireRole({1, 2})
    public Result<List<Student>> list() {
        return Result.ok(studentService.listAll());
    }

    @GetMapping("/classes")
    @RequireRole({1, 2})
    public Result<List<String>> classes() {
        return Result.ok(studentService.listClasses());
    }

    @PostMapping
    @RequireRole({2})
    public Result<Void> create(@RequestBody Student student) {
        studentService.createStudent(student);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @RequireRole({2})
    public Result<Void> update(@PathVariable Integer id, @RequestBody Student student) {
        student.setStuId(id);
        studentService.updateStudent(student);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({2})
    public Result<Void> delete(@PathVariable Integer id) {
        studentService.deleteStudent(id);
        return Result.ok();
    }

    @GetMapping("/me")
    @RequireRole({0})
    public Result<Student> me() {
        return Result.ok(studentService.getMyProfile());
    }

    @PutMapping("/me")
    @RequireRole({0})
    public Result<Void> updateMe(@RequestBody Student student) {
        studentService.updateMyProfile(student);
        return Result.ok();
    }
}
