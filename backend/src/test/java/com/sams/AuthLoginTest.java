package com.sams;

import com.sams.common.BusinessException;
import com.sams.dto.LoginRequest;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthLoginTest {
    private final UserMapper users = mock(UserMapper.class);
    private final JwtUtil jwt = mock(JwtUtil.class);
    private final LoginAttemptService attempts = new LoginAttemptService();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AuthService service = new AuthService(users, mock(RoleMapper.class), mock(StudentMapper.class),
            mock(TeacherMapper.class), mock(CourseMapper.class), mock(ScoreMapper.class), encoder, jwt, attempts);

    private LoginRequest request(String username, String password) {
        var request = new LoginRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }

    private User user(int status) {
        var user = new User();
        user.setUserId(1);
        user.setUserNum("student1");
        user.setUserName("Test Student");
        user.setPassword(encoder.encode("correct123"));
        user.setRoleId(0);
        user.setStatus(status);
        return user;
    }

    @Test
    void unknownAccountAndWrongPasswordHaveSameMessage() {
        var missing = assertThrows(BusinessException.class,
                () -> service.login(request("missing", "wrong123")));
        when(users.selectOne(any())).thenReturn(user(1));
        var wrong = assertThrows(BusinessException.class,
                () -> service.login(request("student1", "wrong123")));

        assertEquals(400, missing.getCode());
        assertEquals(missing.getMessage(), wrong.getMessage());
        assertEquals("账号或密码错误", wrong.getMessage());
        assertEquals(3, attempts.fail("student1")); // 登录失败已计入一次，再失败一次剩 3 次
    }

    @Test
    void correctPasswordStillLogsIn() {
        var user = user(1);
        when(users.selectOne(any())).thenReturn(user);
        when(jwt.createToken(user)).thenReturn("test-token");

        assertEquals("test-token", service.login(request("student1", "correct123")).getToken());
    }

    @Test
    void fifthWrongPasswordStillLocksAccount() {
        when(users.selectOne(any())).thenReturn(user(1));
        for (int i = 0; i < 4; i++) {
            var error = assertThrows(BusinessException.class,
                    () -> service.login(request("student1", "wrong123")));
            assertEquals(400, error.getCode());
            assertEquals("账号或密码错误", error.getMessage());
        }
        assertEquals(0, attempts.lockRemaining("student1"));
        assertEquals(423, assertThrows(BusinessException.class,
                () -> service.login(request("student1", "wrong123"))).getCode());
        assertTrue(attempts.lockRemaining("student1") > 0);
        assertEquals(423, assertThrows(BusinessException.class,
                () -> service.login(request("student1", "correct123"))).getCode());
    }

    @Test
    void disabledAccountKeepsItsOwnError() {
        when(users.selectOne(any())).thenReturn(user(0));
        var error = assertThrows(BusinessException.class,
                () -> service.login(request("student1", "correct123")));

        assertEquals(403, error.getCode());
        assertEquals("该账号已被禁用，请联系管理员", error.getMessage());
    }
}
