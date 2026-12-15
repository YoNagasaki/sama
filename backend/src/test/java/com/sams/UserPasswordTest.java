package com.sams;

import com.sams.common.BusinessException;
import com.sams.entity.User;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.RoleMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.mapper.TeacherMapper;
import com.sams.mapper.UserMapper;
import com.sams.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserPasswordTest {
    private final UserMapper users = mock(UserMapper.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UserServiceImpl service = new UserServiceImpl(mock(RoleMapper.class), mock(StudentMapper.class),
            mock(TeacherMapper.class), mock(ScoreMapper.class), mock(CourseMapper.class), encoder);

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "baseMapper", users);
    }

    private User input() {
        var user = new User();
        user.setUserNum("B05ADMIN");
        user.setUserName("Synthetic Admin");
        user.setRoleId(2);
        user.setStatus(1);
        return user;
    }

    private User existing() {
        var user = input();
        user.setUserId(9);
        user.setPassword(encoder.encode("old123"));
        when(users.selectById(9)).thenReturn(user);
        return user;
    }

    @Test
    void omittedAndEmptyCreatePasswordsUseDefault() {
        service.createUser(input(), null);
        service.createUser(input(), "");

        var captor = ArgumentCaptor.forClass(User.class);
        verify(users, times(2)).insert(captor.capture());
        captor.getAllValues().forEach(user -> assertTrue(encoder.matches("123456", user.getPassword())));
    }

    @Test
    void explicitWhitespaceCreatePasswordIsRejected() {
        assertEquals("密码不能全为空白字符",
                assertThrows(BusinessException.class, () -> service.createUser(input(), "      ")).getMessage());
        verify(users, never()).insert(any(User.class));
    }

    @Test
    void explicitCreatePasswordKeepsSpaces() {
        service.createUser(input(), "  pass123  ");

        var captor = ArgumentCaptor.forClass(User.class);
        verify(users).insert(captor.capture());
        assertTrue(encoder.matches("  pass123  ", captor.getValue().getPassword()));
        assertFalse(encoder.matches("pass123", captor.getValue().getPassword()));
    }

    @Test
    void omittedAndEmptyEditPasswordsKeepOriginal() {
        var user = existing();
        String original = user.getPassword();

        service.updateUser(9, input(), null);
        service.updateUser(9, input(), "");

        assertEquals(original, user.getPassword());
        verify(users, times(2)).updateById(user);
    }

    @Test
    void explicitWhitespaceEditPasswordIsRejected() {
        existing();

        assertEquals("密码不能全为空白字符",
                assertThrows(BusinessException.class, () -> service.updateUser(9, input(), "      ")).getMessage());
        verify(users, never()).updateById(any(User.class));
    }

    @Test
    void explicitEditPasswordKeepsSpaces() {
        var user = existing();

        service.updateUser(9, input(), "  newpass  ");

        assertTrue(encoder.matches("  newpass  ", user.getPassword()));
        assertFalse(encoder.matches("newpass", user.getPassword()));
    }

    @Test
    void resetPasswordStillUsesDefault() {
        var user = existing();

        service.resetPassword(9);

        assertTrue(encoder.matches("123456", user.getPassword()));
    }
}
