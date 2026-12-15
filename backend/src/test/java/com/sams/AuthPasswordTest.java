package com.sams;

import com.sams.common.BusinessException;
import com.sams.dto.LoginRequest;
import com.sams.dto.PasswordRequest;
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
import com.sams.service.AuthService;
import com.sams.service.LoginAttemptService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthPasswordTest {
    private final UserMapper users = mock(UserMapper.class);
    private final JwtUtil jwt = mock(JwtUtil.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AuthService service = new AuthService(users, mock(RoleMapper.class), mock(StudentMapper.class),
            mock(TeacherMapper.class), mock(CourseMapper.class), mock(ScoreMapper.class), encoder, jwt,
            new LoginAttemptService());

    private User user(String password) {
        var user = new User();
        user.setUserId(7);
        user.setUserNum("testuser");
        user.setUserName("Synthetic User");
        user.setRoleId(0);
        user.setStatus(1);
        user.setPassword(password);
        return user;
    }

    private PasswordRequest change(String newPassword) {
        var request = new PasswordRequest();
        request.setOldPassword("old123");
        request.setNewPassword(newPassword);
        return request;
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void allWhitespaceNewPasswordCannotBeSaved() {
        UserContext.set(new AuthUser(7, "testuser", "Synthetic User", 0));

        assertEquals("密码不能全为空白字符",
                assertThrows(BusinessException.class, () -> service.changePassword(change("      "))).getMessage());
    }

    @Test
    void changedPasswordKeepsSurroundingSpaces() {
        UserContext.set(new AuthUser(7, "testuser", "Synthetic User", 0));
        var user = user(encoder.encode("old123"));
        when(users.selectById(7)).thenReturn(user);

        service.changePassword(change("  new123  "));

        assertTrue(encoder.matches("  new123  ", user.getPassword()));
        assertFalse(encoder.matches("new123", user.getPassword()));
        verify(users).updateById(user);
    }

    @Test
    void legacyPlaintextUpgradesAndBcryptStillLogsIn() {
        var user = user("legacy123");
        when(users.selectOne(any())).thenReturn(user);
        when(jwt.createToken(user)).thenReturn("test-token");
        var request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("legacy123");

        assertEquals("test-token", service.login(request).getToken());
        assertTrue(encoder.matches("legacy123", user.getPassword()));
        assertEquals("test-token", service.login(request).getToken());
        verify(users, times(1)).updateById(user);
    }
}
