package com.sams;

import com.sams.common.BusinessException;
import com.sams.controller.ScoreController;
import com.sams.controller.UserController;
import com.sams.entity.Score;
import com.sams.entity.User;
import com.sams.mapper.UserMapper;
import com.sams.security.AuthInterceptor;
import com.sams.security.AuthUser;
import com.sams.security.JwtUtil;
import com.sams.security.UserContext;
import com.sams.service.ScoreService;
import com.sams.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthInterceptorTest {
    private final JwtUtil jwt = new JwtUtil("x".repeat(32), 12);
    private final UserMapper users = mock(UserMapper.class);
    private final AuthInterceptor interceptor = new AuthInterceptor(jwt, users);
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    private User user(int role, int status) {
        var user = new User();
        user.setUserId(7);
        user.setUserNum("testuser");
        user.setUserName("Current Name");
        user.setRoleId(role);
        user.setStatus(status);
        return user;
    }

    private MockHttpServletRequest request(String token) {
        var request = new MockHttpServletRequest("GET", "/api/user/roles");
        if (token != null) request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    private HandlerMethod admin() throws Exception {
        var controller = new UserController(mock(UserService.class));
        return new HandlerMethod(controller, UserController.class.getMethod("roles"));
    }

    private HandlerMethod student() throws Exception {
        var controller = new ScoreController(mock(ScoreService.class));
        return new HandlerMethod(controller, ScoreController.class.getMethod("my"));
    }

    private HandlerMethod teacher() throws Exception {
        var controller = new ScoreController(mock(ScoreService.class));
        return new HandlerMethod(controller, ScoreController.class.getMethod("create", Score.class));
    }

    private void rejected(int code, String token, HandlerMethod handler) {
        var error = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request(token), response, handler));
        assertEquals(code, error.getCode());
        assertNull(UserContext.get());
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void validTokenUsesLatestDatabaseUserAndClearsContext() throws Exception {
        var tokenUser = user(2, 1);
        String token = jwt.createToken(tokenUser);
        var current = user(2, 1);
        current.setUserName("Updated Name");
        when(users.selectById(7)).thenReturn(current);
        var request = request(token);

        assertTrue(interceptor.preHandle(request, response, admin()));
        assertEquals("Updated Name", UserContext.require().getUserName());
        interceptor.afterCompletion(request, response, admin(), null);
        assertNull(UserContext.get());
    }

    @Test
    void missingInvalidAndExpiredTokensAreRejected() throws Exception {
        rejected(401, null, admin());
        rejected(401, "invalid", admin());
        String expired = new JwtUtil("x".repeat(32), -1).createToken(user(2, 1));
        rejected(401, expired, admin());
    }

    @Test
    void disabledAndDeletedUsersLoseAccessImmediately() throws Exception {
        String token = jwt.createToken(user(2, 1));
        when(users.selectById(7)).thenReturn(user(2, 0));
        rejected(401, token, admin());
        when(users.selectById(7)).thenReturn(null);
        rejected(401, token, admin());
    }

    @Test
    void roleChangeRejectsOldTokenAndClearsStaleThreadUser() throws Exception {
        String token = jwt.createToken(user(2, 1));
        when(users.selectById(7)).thenReturn(user(0, 1));
        UserContext.set(new AuthUser(99, "old", "Old User", 2));

        rejected(401, token, admin());
    }

    @Test
    void studentAndTeacherCannotUseAdminEndpoint() throws Exception {
        var student = user(0, 1);
        when(users.selectById(7)).thenReturn(student);
        assertTrue(interceptor.preHandle(request(jwt.createToken(student)), response, student()));
        UserContext.clear();
        rejected(403, jwt.createToken(student), admin());

        var teacher = user(1, 1);
        when(users.selectById(7)).thenReturn(teacher);
        assertTrue(interceptor.preHandle(request(jwt.createToken(teacher)), response, teacher()));
        UserContext.clear();
        rejected(403, jwt.createToken(teacher), admin());
    }

    @Test
    void invalidDatabaseRoleIsRejected() throws Exception {
        String token = jwt.createToken(user(2, 1));
        when(users.selectById(7)).thenReturn(user(9, 1));
        rejected(401, token, admin());
    }
}
