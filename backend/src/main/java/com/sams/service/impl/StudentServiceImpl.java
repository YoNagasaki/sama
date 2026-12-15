package com.sams.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.sams.common.BusinessException;
import com.sams.common.PageResult;
import com.sams.common.Validate;
import com.sams.entity.Score;
import com.sams.entity.Student;
import com.sams.entity.User;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.mapper.UserMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import com.sams.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudentServiceImpl extends ServiceImpl<StudentMapper, Student> implements StudentService {

    private final UserMapper userMapper;

    private final ScoreMapper scoreMapper;

    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<Student> pageStudents(long page, long size, String stuNum, String name,
                                            String className, String major) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        String num = Validate.trim(stuNum);
        String stuName = Validate.trim(name);
        String clazz = Validate.trim(className);
        String majorName = Validate.trim(major);
        if (!num.isEmpty()) {
            wrapper.like(Student::getStuNum, num);
        }
        if (!stuName.isEmpty()) {
            wrapper.like(Student::getStuName, stuName);
        }
        if (!clazz.isEmpty()) {
            wrapper.eq(Student::getStuClass, clazz);
        }
        if (!majorName.isEmpty()) {
            wrapper.like(Student::getMajor, majorName);
        }
        wrapper.orderByAsc(Student::getStuNum);
        Page<Student> result = page(new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100)), wrapper);
        return PageResult.of(result);
    }

    @Override
    public List<Student> listAll() {
        return list(new LambdaQueryWrapper<Student>().orderByAsc(Student::getStuNum));
    }

    @Override
    public List<String> listClasses() {
        return list(new LambdaQueryWrapper<Student>().orderByAsc(Student::getStuClass)).stream()
                .map(Student::getStuClass)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(clazz -> !clazz.isEmpty())
                .distinct()
                .toList();
    }

    @Override
    public Student getByStuNum(String stuNum) {
        return getOne(new LambdaQueryWrapper<Student>().eq(Student::getStuNum, stuNum).last("limit 1"), false);
    }

    @Override
    @Transactional
    public void createStudent(Student student) {
        validate(student, true);
        User account = studentAccount(student.getStuNum());
        save(student);
        if (account == null) {
            User user = new User();
            user.setUserNum(student.getStuNum());
            user.setUserName(student.getStuName());
            user.setPhone("");
            user.setRoleId(0);
            user.setStatus(1);
            user.setPassword(passwordEncoder.encode("123456"));
            userMapper.insert(user);
        }
    }

    private void validate(Student student, boolean checkNum) {
        String num = Validate.trim(student.getStuNum());
        Validate.notBlank(num, "请输入学号");
        Validate.isTrue(num.matches("^[A-Za-z0-9]{4,20}$"), "学号格式不正确（4-20 位字母或数字）");
        Validate.notBlank(Validate.trim(student.getStuName()), "请输入学生姓名");
        Validate.maxLength(student.getStuName(), 30, "姓名长度不能超过 30 个字符");
        Validate.notBlank(Validate.trim(student.getStuSex()), "请选择性别");
        Validate.maxLength(student.getStuSex(), 10, "性别格式不正确");
        Validate.notNull(student.getStuAge(), "请输入年龄");
        Validate.isTrue(student.getStuAge() > 0 && student.getStuAge() < 120, "年龄需在 1-119 之间");
        Validate.maxLength(student.getStuClass(), 20, "班级长度不能超过 20 个字符");
        Validate.maxLength(student.getMajor(), 30, "专业长度不能超过 30 个字符");
        Validate.maxLength(student.getDepartment(), 30, "院系长度不能超过 30 个字符");
        student.setStuNum(num);
        if (checkNum) {
            Long exists = baseMapper.selectCount(new LambdaQueryWrapper<Student>().eq(Student::getStuNum, num));
            if (exists != null && exists > 0) {
                throw new BusinessException("学号已存在，请勿重复添加");
            }
        }
    }

    @Override
    @Transactional
    public void updateStudent(Student payload) {
        Student student = getById(payload.getStuId());
        if (student == null) {
            throw new BusinessException("学生不存在");
        }
        User account = studentAccount(student.getStuNum());
        payload.setStuId(student.getStuId());
        payload.setStuNum(student.getStuNum());
        validate(payload, false);
        updateById(payload);
        syncStudent(payload, account);
    }

    private User studentAccount(String stuNum) {
        User account = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUserNum, stuNum).last("limit 1"));
        if (account != null && !Objects.equals(account.getRoleId(), 0)) {
            throw new BusinessException("学号关联了非学生账号，请联系管理员核对");
        }
        return account;
    }

    private void syncStudent(Student student, User account) {
        if (account != null && !student.getStuName().equals(account.getUserName())) {
            User update = new User();
            update.setUserName(student.getStuName());
            int changed = userMapper.update(update, new LambdaUpdateWrapper<User>()
                    .eq(User::getUserId, account.getUserId()).eq(User::getRoleId, 0));
            Validate.isTrue(changed == 1, "学生账号关联已变化，请联系管理员核对");
        }
        Score update = new Score();
        update.setStuName(student.getStuName());
        update.setStuClass(student.getStuClass());
        update.setMajor(student.getMajor());
        scoreMapper.update(update, new LambdaUpdateWrapper<Score>().eq(Score::getStuNum, student.getStuNum()));
    }

    @Override
    @Transactional
    public void deleteStudent(Integer id) {
        Student student = getById(id);
        if (student == null) {
            throw new BusinessException("学生不存在");
        }
        long scoreCount = scoreMapper.selectCount(new LambdaQueryWrapper<Score>()
                .eq(Score::getStuNum, student.getStuNum()));
        if (scoreCount > 0) {
            throw new BusinessException("该学生存在 " + scoreCount + " 条成绩记录，请先删除相关成绩");
        }
        User account = studentAccount(student.getStuNum());
        if (account != null) {
            int deleted = userMapper.delete(new LambdaQueryWrapper<User>()
                    .eq(User::getUserId, account.getUserId()).eq(User::getRoleId, 0));
            Validate.isTrue(deleted == 1, "学生账号关联已变化，请联系管理员核对");
        }
        removeById(id);
    }

    @Override
    public Student getMyProfile() {
        AuthUser current = UserContext.require();
        Student student = getByStuNum(current.getUserNum());
        if (student == null) {
            throw new BusinessException("未找到你的学生档案，请联系管理员");
        }
        return student;
    }

    @Override
    @Transactional
    public void updateMyProfile(Student payload) {
        Student current = getMyProfile();
        payload.setStuId(current.getStuId());
        updateStudent(payload);
    }
}
