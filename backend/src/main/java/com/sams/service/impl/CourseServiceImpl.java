package com.sams.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.sams.common.BusinessException;
import com.sams.common.PageResult;
import com.sams.common.Validate;
import com.sams.entity.Course;
import com.sams.entity.Score;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements CourseService {

    private final ScoreMapper scoreMapper;

    @Override
    public PageResult<Course> pageCourses(long page, long size, String courseName, String teacher) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        String name = Validate.trim(courseName);
        String tea = Validate.trim(teacher);
        if (!name.isEmpty()) {
            wrapper.like(Course::getCourseName, name);
        }
        if (!tea.isEmpty()) {
            wrapper.like(Course::getCourseTeacher, tea);
        }
        wrapper.orderByAsc(Course::getCourseId);
        Page<Course> result = page(new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100)), wrapper);
        return PageResult.of(result);
    }

    @Override
    public List<Course> listAll() {
        return list(new LambdaQueryWrapper<Course>().orderByAsc(Course::getCourseId));
    }

    @Override
    public List<Course> listByTeacher(String teacherName) {
        return list(new LambdaQueryWrapper<Course>()
                .eq(Course::getCourseTeacher, teacherName)
                .orderByAsc(Course::getCourseId));
    }

    @Override
    @Transactional
    public void createCourse(Course course) {
        validate(course);
        save(course);
    }

    private void validate(Course course) {
        String name = Validate.trim(course.getCourseName());
        Validate.notBlank(name, "请输入课程名称");
        Validate.maxLength(name, 50, "课程名称长度不能超过 50 个字符");
        Validate.notNull(course.getCourseCredit(), "请输入学分");
        Validate.isTrue(course.getCourseCredit() > 0 && course.getCourseCredit() <= 20, "学分需在 1-20 之间");
        Validate.notNull(course.getCourseHours(), "请输入学时");
        Validate.isTrue(course.getCourseHours() > 0 && course.getCourseHours() <= 500, "学时需在 1-500 之间");
        Validate.notBlank(Validate.trim(course.getCourseTeacher()), "请输入任课教师");
        Validate.maxLength(course.getCourseTeacher(), 30, "任课教师长度不能超过 30 个字符");
        Validate.notNull(course.getCourseDate(), "请选择开课时间");
        course.setCourseName(name);
        Long exists = baseMapper.selectCount(new LambdaQueryWrapper<Course>().eq(Course::getCourseName, name));
        if (exists != null && exists > 0) {
            throw new BusinessException("课程名称已存在");
        }
    }

    @Override
    @Transactional
    public void updateCourse(Course payload) {
        Course course = getById(payload.getCourseId());
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        String name = Validate.trim(payload.getCourseName());
        Validate.notBlank(name, "请输入课程名称");
        Validate.maxLength(name, 50, "课程名称长度不能超过 50 个字符");
        Validate.notNull(payload.getCourseCredit(), "请输入学分");
        Validate.isTrue(payload.getCourseCredit() > 0 && payload.getCourseCredit() <= 20, "学分需在 1-20 之间");
        Validate.notNull(payload.getCourseHours(), "请输入学时");
        Validate.isTrue(payload.getCourseHours() > 0 && payload.getCourseHours() <= 500, "学时需在 1-500 之间");
        Validate.notBlank(Validate.trim(payload.getCourseTeacher()), "请输入任课教师");
        Validate.notNull(payload.getCourseDate(), "请选择开课时间");
        Course sameName = getOne(new LambdaQueryWrapper<Course>().eq(Course::getCourseName, name).last("limit 1"), false);
        if (sameName != null && !sameName.getCourseId().equals(payload.getCourseId())) {
            throw new BusinessException("课程名称已存在");
        }
        payload.setCourseName(name);
        Validate.isTrue(updateById(payload), "课程修改失败，请重试");
        if (!course.getCourseName().equals(name)) {
            Score update = new Score();
            update.setCourseName(name);
            try {
                scoreMapper.update(update, new LambdaUpdateWrapper<Score>()
                        .eq(Score::getCourseName, course.getCourseName()));
            } catch (DuplicateKeyException e) {
                throw new BusinessException("课程改名会造成重复成绩，请先人工核对");
            }
        }
    }

    @Override
    @Transactional
    public void deleteCourse(Integer id) {
        Course course = getById(id);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        long scoreCount = scoreMapper.selectCount(new LambdaQueryWrapper<Score>()
                .eq(Score::getCourseName, course.getCourseName()));
        if (scoreCount > 0) {
            throw new BusinessException("该课程已录入 " + scoreCount + " 条成绩，请先删除相关成绩");
        }
        removeById(id);
    }
}
