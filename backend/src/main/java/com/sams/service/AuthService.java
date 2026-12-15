package com.sams.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sams.common.BusinessException;
import com.sams.common.Validate;
import com.sams.dto.LoginRequest;
import com.sams.dto.LoginResponse;
import com.sams.dto.PasswordRequest;
import com.sams.dto.ProfileRequest;
import com.sams.dto.RegisterRequest;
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
import com.sams.security.JwtUtil;
import com.sams.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 登录、注册、修改密码、个人信息维护。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String DEFAULT_DEPARTMENT = "智慧广电学院";

    private final UserMapper userMapper;

    private final RoleMapper roleMapper;

    private final StudentMapper studentMapper;

    private final TeacherMapper teacherMapper;

    private final CourseMapper courseMapper;

    private final ScoreMapper scoreMapper;

    private final PasswordEncoder passwordEncoder;

    private final JwtUtil jwtUtil;

    private final LoginAttemptService loginAttemptService;

    public LoginResponse login(LoginRequest request) {
        String username = Validate.trim(request.getUsername());
        String password = request.getPassword() == null ? "" : request.getPassword();
        Validate.isTrue(!username.isEmpty() && !password.isEmpty(), "请输入账号和密码");

        long remaining = loginAttemptService.lockRemaining(username);
        if (remaining > 0) {
            long minutes = Math.max(1, (remaining + 59999) / 60000);
            throw new BusinessException(423, "账号已锁定，请 " + minutes + " 分钟后再试");
        }

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUserNum, username)
                .last("limit 1"));
        if (user == null) {
            throw new BusinessException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "该账号已被禁用，请联系管理员");
        }

        if (!matches(password, user.getPassword())) {
            int left = loginAttemptService.fail(username);
            if (left <= 0) {
                throw new BusinessException(423, "密码错误次数过多，账号已锁定 10 分钟");
            }
            throw new BusinessException("账号或密码错误");
        }

        loginAttemptService.success(username);

        // 兼容历史明文密码：登录成功后自动升级为 BCrypt
        if (!isBcrypt(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(password));
            userMapper.updateById(user);
        }
        return buildLoginResponse(user, jwtUtil.createToken(user));
    }

    private boolean matches(String raw, String stored) {
        if (stored == null) {
            return false;
        }
        if (isBcrypt(stored)) {
            return passwordEncoder.matches(raw, stored);
        }
        return Objects.equals(raw, stored);
    }

    private boolean isBcrypt(String stored) {
        return stored != null && (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$"));
    }

    private LoginResponse buildLoginResponse(User user, String token) {
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setUserId(user.getUserId());
        response.setUserNum(user.getUserNum());
        response.setUserName(user.getUserName());
        response.setPhone(user.getPhone());
        response.setRoleId(user.getRoleId());
        Role role = roleMapper.selectById(user.getRoleId());
        response.setRoleName(role == null ? "未知角色" : role.getRoleName());
        return response;
    }

    public LoginResponse currentUser() {
        AuthUser current = UserContext.require();
        User user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return buildLoginResponse(user, null);
    }

    public void logout() {
        // JWT 无状态，前端清除令牌即可；此处保留接口便于扩展黑名单
    }

    @Transactional
    public void register(RegisterRequest request) {
        String stuNum = Validate.trim(request.getStuNum());
        String stuName = Validate.trim(request.getStuName());
        String phone = Validate.trim(request.getPhone());
        String stuClass = Validate.trim(request.getStuClass());
        String major = Validate.trim(request.getMajor());
        String password = request.getPassword() == null ? "" : request.getPassword();
        String confirm = request.getConfirmPassword() == null ? "" : request.getConfirmPassword();

        Validate.notBlank(stuNum, "请输入学号");
        Validate.isTrue(stuNum.matches("^[A-Za-z0-9]{4,20}$"), "学号格式不正确（4-20 位字母或数字）");
        Validate.notBlank(stuName, "请输入姓名");
        Validate.maxLength(stuName, 30, "姓名长度不能超过 30 个字符");
        Validate.notBlank(phone, "请输入手机号");
        Validate.isTrue(phone.matches("^1[3-9]\\d{9}$"), "手机号格式不正确");
        Validate.isTrue(password.length() >= 6 && password.length() <= 20, "密码长度需为 6-20 位");
        Validate.isTrue(password.equals(confirm), "两次输入的密码不一致");
        Validate.maxLength(stuClass, 20, "班级长度不能超过 20 个字符");
        Validate.maxLength(major, 30, "专业长度不能超过 30 个字符");

        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUserNum, stuNum));
        if (exists != null && exists > 0) {
            throw new BusinessException("该学号已注册，请直接登录");
        }

        Long teacherExists = teacherMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getTeaNum, stuNum));
        if (teacherExists != null && teacherExists > 0) {
            throw new BusinessException("该编号已被教师档案占用，不能注册学生账号");
        }

        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStuNum, stuNum)
                .last("limit 1"));
        if (student != null && !stuName.equals(student.getStuName())) {
            throw new BusinessException("学号与姓名不匹配，请核对后再注册");
        }

        User user = new User();
        user.setUserNum(stuNum);
        user.setUserName(stuName);
        user.setPhone(phone);
        user.setRoleId(0);
        user.setStatus(1);
        user.setPassword(passwordEncoder.encode(password));
        userMapper.insert(user);

        if (student == null) {
            Student entity = new Student();
            entity.setStuNum(stuNum);
            entity.setStuName(stuName);
            entity.setStuSex("未填写");
            entity.setStuAge(20);
            entity.setStuClass(stuClass);
            entity.setMajor(major);
            entity.setDepartment(DEFAULT_DEPARTMENT);
            studentMapper.insert(entity);
        }
    }

    @Transactional
    public void changePassword(PasswordRequest request) {
        AuthUser current = UserContext.require();
        String oldPassword = request.getOldPassword() == null ? "" : request.getOldPassword();
        String newPassword = request.getNewPassword() == null ? "" : request.getNewPassword();
        Validate.notBlank(oldPassword, "请输入原密码");
        Validate.isTrue(newPassword.length() >= 6 && newPassword.length() <= 20, "新密码长度需为 6-20 位");

        User user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        if (!matches(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (oldPassword.equals(newPassword)) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }

    @Transactional
    public void updateProfile(ProfileRequest request) {
        AuthUser current = UserContext.require();
        User user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        String newName = Validate.trim(request.getUserName());
        Validate.notBlank(newName, "姓名不能为空");
        Validate.maxLength(newName, 30, "姓名长度不能超过 30 个字符");
        String phone = Validate.trim(request.getPhone());
        if (!phone.isEmpty()) {
            Validate.isTrue(phone.matches("^1[3-9]\\d{9}$"), "手机号格式不正确");
        }

        String oldName = user.getUserName();
        user.setUserName(newName);
        user.setPhone(phone);
        userMapper.updateById(user);

        if (user.getRoleId() != null && user.getRoleId() == 0) {
            Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                    .eq(Student::getStuNum, user.getUserNum())
                    .last("limit 1"));
            if (student != null && !student.getStuName().equals(newName)) {
                student.setStuName(newName);
                studentMapper.updateById(student);
                Score score = new Score();
                score.setStuName(newName);
                scoreMapper.update(score, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Score>()
                        .eq(Score::getStuNum, user.getUserNum()));
            }
        } else if (user.getRoleId() != null && user.getRoleId() == 1) {
            Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                    .eq(Teacher::getTeaNum, user.getUserNum())
                    .last("limit 1"));
            if (teacher != null && !teacher.getTeaName().equals(newName)) {
                teacher.setTeaName(newName);
                teacherMapper.updateById(teacher);
                Course course = new Course();
                course.setCourseTeacher(newName);
                courseMapper.update(course, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Course>()
                        .eq(Course::getCourseTeacher, oldName));
            }
        }
    }
}
