package com.sams.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.sams.common.BusinessException;
import com.sams.common.PageResult;
import com.sams.common.Validate;
import com.sams.entity.Course;
import com.sams.entity.Teacher;
import com.sams.entity.User;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.TeacherMapper;
import com.sams.mapper.UserMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import com.sams.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherServiceImpl extends ServiceImpl<TeacherMapper, Teacher> implements TeacherService {

    private final UserMapper userMapper;

    private final CourseMapper courseMapper;

    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<Teacher> pageTeachers(long page, long size, String name, String teaCourse, String teaNum) {
        LambdaQueryWrapper<Teacher> wrapper = new LambdaQueryWrapper<>();
        String teaName = Validate.trim(name);
        String course = Validate.trim(teaCourse);
        String num = Validate.trim(teaNum);
        if (!teaName.isEmpty()) {
            wrapper.like(Teacher::getTeaName, teaName);
        }
        if (!course.isEmpty()) {
            wrapper.like(Teacher::getTeaCourse, course);
        }
        if (!num.isEmpty()) {
            wrapper.like(Teacher::getTeaNum, num);
        }
        wrapper.orderByAsc(Teacher::getTeaNum);
        Page<Teacher> result = page(new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100)), wrapper);
        return PageResult.of(result);
    }

    @Override
    public List<Teacher> listAll() {
        return list(new LambdaQueryWrapper<Teacher>().orderByAsc(Teacher::getTeaNum));
    }

    @Override
    public Teacher getByTeaNum(String teaNum) {
        return getOne(new LambdaQueryWrapper<Teacher>().eq(Teacher::getTeaNum, teaNum).last("limit 1"), false);
    }

    @Override
    @Transactional
    public void createTeacher(Teacher teacher) {
        validate(teacher, true);
        User account = teacherAccount(teacher.getTeaNum());
        save(teacher);
        if (account == null) {
            User user = new User();
            user.setUserNum(teacher.getTeaNum());
            user.setUserName(teacher.getTeaName());
            user.setPhone("");
            user.setRoleId(1);
            user.setStatus(1);
            user.setPassword(passwordEncoder.encode(teacher.getTeaNum()));
            userMapper.insert(user);
        }
    }

    private void validate(Teacher teacher, boolean checkNum) {
        String num = Validate.trim(teacher.getTeaNum());
        Validate.notBlank(num, "请输入工号");
        Validate.isTrue(num.matches("^[A-Za-z0-9]{4,20}$"), "工号格式不正确（4-20 位字母或数字）");
        Validate.notBlank(Validate.trim(teacher.getTeaName()), "请输入教师姓名");
        Validate.maxLength(teacher.getTeaName(), 30, "姓名长度不能超过 30 个字符");
        Validate.notBlank(Validate.trim(teacher.getTeaSex()), "请选择性别");
        Validate.maxLength(teacher.getTeaSex(), 10, "性别长度不能超过 10 个字符");
        Validate.notNull(teacher.getTeaAge(), "请输入年龄");
        Validate.isTrue(teacher.getTeaAge() > 0 && teacher.getTeaAge() < 120, "年龄需在 1-119 之间");
        Validate.maxLength(teacher.getTeaCourse(), 50, "所任课程长度不能超过 50 个字符");
        Validate.maxLength(teacher.getMajor(), 30, "专业长度不能超过 30 个字符");
        Validate.maxLength(teacher.getDepartment(), 30, "院系长度不能超过 30 个字符");
        teacher.setTeaNum(num);
        if (checkNum) {
            Long exists = baseMapper.selectCount(new LambdaQueryWrapper<Teacher>().eq(Teacher::getTeaNum, num));
            if (exists != null && exists > 0) {
                throw new BusinessException("工号已存在，请勿重复添加");
            }
        }
    }

    private User teacherAccount(String teaNum) {
        User account = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUserNum, teaNum).last("limit 1"));
        if (account != null && !Integer.valueOf(1).equals(account.getRoleId())) {
            throw new BusinessException("工号关联了非教师账号，请联系管理员核对");
        }
        return account;
    }

    @Override
    @Transactional
    public void updateTeacher(Teacher payload) {
        Teacher teacher = getById(payload.getTeaId());
        if (teacher == null) {
            throw new BusinessException("教师不存在");
        }
        String oldName = teacher.getTeaName();
        payload.setTeaId(teacher.getTeaId());
        payload.setTeaNum(teacher.getTeaNum());
        validate(payload, false);
        User account = teacherAccount(payload.getTeaNum());
        if (!oldName.equals(payload.getTeaName())) {
            Long oldMatches = baseMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                    .eq(Teacher::getTeaName, oldName));
            Long newMatches = baseMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                    .eq(Teacher::getTeaName, payload.getTeaName()));
            if (oldMatches == null || oldMatches != 1 || (newMatches != null && newMatches > 0)) {
                throw new BusinessException("教师姓名存在重名，无法安全同步课程，请联系管理员核对");
            }
        }
        updateById(payload);

        if (account != null && !payload.getTeaName().equals(account.getUserName())) {
            User update = new User();
            update.setUserName(payload.getTeaName());
            int changed = userMapper.update(update, new LambdaUpdateWrapper<User>()
                    .eq(User::getUserId, account.getUserId()).eq(User::getRoleId, 1));
            if (changed != 1) {
                throw new BusinessException("教师账号关联已变化，请重试或联系管理员");
            }
        }
        if (!oldName.equals(payload.getTeaName())) {
            Course update = new Course();
            update.setCourseTeacher(payload.getTeaName());
            courseMapper.update(update, new LambdaUpdateWrapper<Course>().eq(Course::getCourseTeacher, oldName));
        }
    }

    @Override
    @Transactional
    public void deleteTeacher(Integer id) {
        Teacher teacher = getById(id);
        if (teacher == null) {
            throw new BusinessException("教师不存在");
        }
        long courseCount = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getCourseTeacher, teacher.getTeaName()));
        if (courseCount > 0) {
            throw new BusinessException("该教师负责 " + courseCount + " 门课程，请先调整课程任课教师");
        }
        User account = teacherAccount(teacher.getTeaNum());
        if (account != null) {
            int deleted = userMapper.delete(new LambdaQueryWrapper<User>()
                    .eq(User::getUserId, account.getUserId()).eq(User::getRoleId, 1));
            if (deleted != 1) {
                throw new BusinessException("教师账号关联已变化，请重试或联系管理员");
            }
        }
        removeById(id);
    }

    @Override
    public Teacher getMyProfile() {
        AuthUser current = UserContext.require();
        Teacher teacher = getByTeaNum(current.getUserNum());
        if (teacher == null) {
            throw new BusinessException("未找到你的教师档案，请联系管理员");
        }
        return teacher;
    }

    @Override
    @Transactional
    public void updateMyProfile(Teacher payload) {
        Teacher current = getMyProfile();
        payload.setTeaId(current.getTeaId());
        updateTeacher(payload);
    }
}
