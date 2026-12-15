package com.sams.controller;

import com.sams.common.PageResult;
import com.sams.common.Result;
import com.sams.entity.Teacher;
import com.sams.security.RequireRole;
import com.sams.service.TeacherService;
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
 * 教师管理接口。
 */
@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @GetMapping("/page")
    @RequireRole({2})
    public Result<PageResult<Teacher>> page(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String name,
                                            @RequestParam(required = false) String teaCourse,
                                            @RequestParam(required = false) String teaNum) {
        return Result.ok(teacherService.pageTeachers(page, size, name, teaCourse, teaNum));
    }

    @GetMapping("/list")
    @RequireRole({2})
    public Result<List<Teacher>> list() {
        return Result.ok(teacherService.listAll());
    }

    @PostMapping
    @RequireRole({2})
    public Result<Void> create(@RequestBody Teacher teacher) {
        teacherService.createTeacher(teacher);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @RequireRole({2})
    public Result<Void> update(@PathVariable Integer id, @RequestBody Teacher teacher) {
        teacher.setTeaId(id);
        teacherService.updateTeacher(teacher);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({2})
    public Result<Void> delete(@PathVariable Integer id) {
        teacherService.deleteTeacher(id);
        return Result.ok();
    }

    @GetMapping("/me")
    @RequireRole({1})
    public Result<Teacher> me() {
        return Result.ok(teacherService.getMyProfile());
    }

    @PutMapping("/me")
    @RequireRole({1})
    public Result<Void> updateMe(@RequestBody Teacher teacher) {
        teacherService.updateMyProfile(teacher);
        return Result.ok();
    }
}
