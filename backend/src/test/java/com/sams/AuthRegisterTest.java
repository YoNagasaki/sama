package com.sams;

import com.sams.common.BusinessException;
import com.sams.dto.RegisterRequest;
import com.sams.entity.Student;
import com.sams.entity.User;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.RoleMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.mapper.TeacherMapper;
import com.sams.mapper.UserMapper;
import com.sams.security.JwtUtil;
import com.sams.service.AuthService;
import com.sams.service.LoginAttemptService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthRegisterTest {
    private final UserMapper users = mock(UserMapper.class);
    private final StudentMapper students = mock(StudentMapper.class);
    private final TeacherMapper teachers = mock(TeacherMapper.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AuthService service = new AuthService(users, mock(RoleMapper.class), students, teachers,
            mock(CourseMapper.class), mock(ScoreMapper.class), encoder, mock(JwtUtil.class),
            new LoginAttemptService());

    private RegisterRequest request() {
        var request = new RegisterRequest();
        request.setStuNum("S100");
        request.setStuName("Synthetic Student");
        request.setPhone("13800000001");
        request.setStuClass("TestClass");
        request.setMajor("TestMajor");
        request.setPassword("Pass1234");
        request.setConfirmPassword("Pass1234");
        return request;
    }

    @Test
    void ordinaryStudentCanRegister() {
        service.register(request());

        var userCaptor = ArgumentCaptor.forClass(User.class);
        verify(users).insert(userCaptor.capture());
        assertEquals(0, userCaptor.getValue().getRoleId());
        assertTrue(encoder.matches("Pass1234", userCaptor.getValue().getPassword()));
        verify(students).insert(any(Student.class));
    }

    @Test
    void teacherNumberWithoutLoginAccountCannotRegisterAsStudent() {
        when(teachers.selectCount(any())).thenReturn(1L);

        var error = assertThrows(BusinessException.class, () -> service.register(request()));

        assertEquals("该编号已被教师档案占用，不能注册学生账号", error.getMessage());
        verify(users, never()).insert(any(User.class));
        verify(students, never()).insert(any(Student.class));
    }

    @Test
    void existingAccountStillCannotRegisterAgain() {
        when(users.selectCount(any())).thenReturn(1L);

        assertEquals("该学号已注册，请直接登录",
                assertThrows(BusinessException.class, () -> service.register(request())).getMessage());
        verify(users, never()).insert(any(User.class));
        verify(students, never()).insert(any(Student.class));
    }

    @Test
    void existingStudentMustHaveMatchingName() {
        var student = new Student();
        student.setStuNum("S100");
        student.setStuName("Different Name");
        when(students.selectOne(any())).thenReturn(student);

        assertEquals("学号与姓名不匹配，请核对后再注册",
                assertThrows(BusinessException.class, () -> service.register(request())).getMessage());
        verify(users, never()).insert(any(User.class));
        verify(students, never()).insert(any(Student.class));
    }

    @Test
    void matchingStudentProfileIsReused() {
        var student = new Student();
        student.setStuNum("S100");
        student.setStuName("Synthetic Student");
        when(students.selectOne(any())).thenReturn(student);

        service.register(request());

        verify(users).insert(any(User.class));
        verify(students, never()).insert(any(Student.class));
    }

    @Test
    void allWhitespacePasswordCannotRegister() {
        var request = request();
        request.setPassword("      ");
        request.setConfirmPassword("      ");

        assertEquals("密码不能全为空白字符",
                assertThrows(BusinessException.class, () -> service.register(request)).getMessage());
        verify(users, never()).insert(any(User.class));
        verify(students, never()).insert(any(Student.class));
    }

    @Test
    void registrationKeepsPasswordSpaces() {
        var request = request();
        request.setPassword("  Pass123  ");
        request.setConfirmPassword("  Pass123  ");

        service.register(request);

        var userCaptor = ArgumentCaptor.forClass(User.class);
        verify(users).insert(userCaptor.capture());
        assertTrue(encoder.matches("  Pass123  ", userCaptor.getValue().getPassword()));
        assertFalse(encoder.matches("Pass123", userCaptor.getValue().getPassword()));
    }

    @Test
    void registrationKeepsSixToTwentyCharacterLimit() {
        for (String password : new String[]{"12345", "x".repeat(21)}) {
            var request = request();
            request.setPassword(password);
            request.setConfirmPassword(password);
            assertEquals("密码长度需为 6-20 位",
                    assertThrows(BusinessException.class, () -> service.register(request)).getMessage());
        }
    }
}
