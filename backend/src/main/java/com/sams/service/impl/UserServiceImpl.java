package com.sams.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.sams.common.BusinessException;
import com.sams.common.PageResult;
import com.sams.common.Validate;
import com.sams.entity.Course;
import com.sams.entity.Role;
import com.sams.entity.Score;
import com.sams.entity.Student;
import com.sams.entity.Teacher;
import com.sams.entity.User;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.RoleMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.mapper.TeacherMapper;
import com.sams.mapper.UserMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import com.sams.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private static final String DEFAULT_PASSWORD = "123456";

    private final RoleMapper roleMapper;

    private final StudentMapper studentMapper;

    private final TeacherMapper teacherMapper;

    private final ScoreMapper scoreMapper;

    private final CourseMapper courseMapper;

    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<User> pageUsers(long page, long size, String keyword, Integer roleId, Integer status) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        Validate.isTrue(status == null || status == 0 || status == 1, "账号状态只能为 0 或 1");
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        String kw = Validate.trim(keyword);
        if (!kw.isEmpty()) {
            wrapper.and(w -> w.like(User::getUserNum, kw)
                    .or().like(User::getUserName, kw)
                    .or().like(User::getPhone, kw));
        }
        if (roleId != null) {
            wrapper.eq(User::getRoleId, roleId);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getUserId);
        Page<User> result = page(new Page<>(safePage, safeSize), wrapper);
        Map<Integer, String> roles = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(Role::getRoleId, Role::getRoleName, (a, b) -> a));
        result.getRecords().forEach(item -> {
            item.setPassword(null);
            item.setRoleName(roles.get(item.getRoleId()));
        });
        return PageResult.of(result);
    }

    @Override
    @Transactional
    public void createUser(User user, String password) {
        String userNum = Validate.trim(user.getUserNum());
        String userName = Validate.trim(user.getUserName());
        String phone = Validate.trim(user.getPhone());
        Validate.notBlank(userNum, "请输入登录账号");
        Validate.isTrue(userNum.matches("^[A-Za-z0-9]{4,20}$"), "账号格式不正确（4-20 位字母或数字）");
        Validate.notBlank(userName, "请输入用户姓名");
        Validate.maxLength(userName, 30, "姓名长度不能超过 30 个字符");
        if (!phone.isEmpty()) {
            Validate.isTrue(phone.matches("^1[3-9]\\d{9}$"), "手机号格式不正确");
        }
        Integer roleId = user.getRoleId() == null ? 0 : user.getRoleId();
        Validate.isTrue(roleId >= 0 && roleId <= 2, "角色不正确");
        Validate.isTrue(user.getStatus() == null || user.getStatus() == 0 || user.getStatus() == 1, "状态不正确");

        Long exists = baseMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUserNum, userNum));
        if (exists != null && exists > 0) {
            throw new BusinessException("登录账号已存在");
        }

        String rawPassword = password == null || password.isEmpty() ? DEFAULT_PASSWORD : password;
        Validate.password(rawPassword, "密码长度需为 6-20 位");

        User entity = new User();
        entity.setUserNum(userNum);
        entity.setUserName(userName);
        entity.setPhone(phone);
        entity.setRoleId(roleId);
        entity.setStatus(user.getStatus() == null ? 1 : user.getStatus());
        entity.setPassword(passwordEncoder.encode(rawPassword));
        save(entity);

        if (roleId == 0) {
            ensureStudentProfile(entity);
        }
    }

    private void ensureStudentProfile(User user) {
        Long exists = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getStuNum, user.getUserNum()));
        if (exists == null || exists == 0) {
            Student student = new Student();
            student.setStuNum(user.getUserNum());
            student.setStuName(user.getUserName());
            student.setStuSex("未填写");
            student.setStuAge(20);
            student.setStuClass("");
            student.setMajor("");
            student.setDepartment("智慧广电学院");
            studentMapper.insert(student);
        }
    }

    @Override
    @Transactional
    public void updateUser(Integer id, User payload, String password) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        String userName = Validate.trim(payload.getUserName());
        Validate.notBlank(userName, "请输入用户姓名");
        Validate.maxLength(userName, 30, "姓名长度不能超过 30 个字符");
        String phone = Validate.trim(payload.getPhone());
        if (!phone.isEmpty()) {
            Validate.isTrue(phone.matches("^1[3-9]\\d{9}$"), "手机号格式不正确");
        }
        if (payload.getRoleId() != null) {
            Validate.isTrue(payload.getRoleId() >= 0 && payload.getRoleId() <= 2, "角色不正确");
        }
        if (payload.getStatus() != null) {
            Validate.isTrue(payload.getStatus() == 0 || payload.getStatus() == 1, "状态不正确");
        }

        String oldName = user.getUserName();
        user.setUserName(userName);
        user.setPhone(phone);
        if (payload.getRoleId() != null) {
            user.setRoleId(payload.getRoleId());
        }
        if (payload.getStatus() != null) {
            user.setStatus(payload.getStatus());
        }
        if (password != null && !password.isEmpty()) {
            Validate.password(password, "密码长度需为 6-20 位");
            user.setPassword(passwordEncoder.encode(password));
        }
        updateById(user);
        syncName(user, oldName, userName);
    }

    private void syncName(User user, String oldName, String newName) {
        if (Objects.equals(oldName, newName)) {
            return;
        }
        if (Objects.equals(user.getRoleId(), 0)) {
            Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                    .eq(Student::getStuNum, user.getUserNum()).last("limit 1"));
            if (student != null) {
                student.setStuName(newName);
                studentMapper.updateById(student);
            }
            Score update = new Score();
            update.setStuName(newName);
            scoreMapper.update(update, new LambdaUpdateWrapper<Score>().eq(Score::getStuNum, user.getUserNum()));
        } else if (Objects.equals(user.getRoleId(), 1)) {
            Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                    .eq(Teacher::getTeaNum, user.getUserNum()).last("limit 1"));
            if (teacher != null) {
                teacher.setTeaName(newName);
                teacherMapper.updateById(teacher);
            }
            Course update = new Course();
            update.setCourseTeacher(newName);
            courseMapper.update(update, new LambdaUpdateWrapper<Course>().eq(Course::getCourseTeacher, oldName));
        }
    }

    @Override
    @Transactional
    public void deleteUser(Integer id) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        AuthUser current = UserContext.require();
        if (Objects.equals(current.getUserId(), id)) {
            throw new BusinessException("不能删除当前登录的账号");
        }
        if (Objects.equals(user.getRoleId(), 2)) {
            long admins = count(new LambdaQueryWrapper<User>().eq(User::getRoleId, 2));
            if (admins <= 1) {
                throw new BusinessException("系统至少保留一名管理员账号，无法删除");
            }
        }
        removeById(id);
    }

    @Override
    public void resetPassword(Integer id) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        updateById(user);
    }

    @Override
    public List<Role> listRoles() {
        return roleMapper.selectList(new LambdaQueryWrapper<Role>().orderByAsc(Role::getRoleId));
    }
}
