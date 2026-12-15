package com.sams.security;

import com.sams.common.BusinessException;
import com.sams.entity.User;
import com.sams.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Objects;

/**
 * 登录鉴权拦截器：校验 JWT 并按 @RequireRole 做角色控制。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        UserContext.clear();
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BusinessException(401, "未登录或登录已失效，请重新登录");
        }

        Integer userId;
        Integer tokenRole;
        String userNum;
        try {
            Claims claims = jwtUtil.parse(header.substring(7));
            userId = claims.get("userId", Integer.class);
            tokenRole = claims.get("roleId", Integer.class);
            userNum = claims.getSubject();
        } catch (Exception e) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }
        if (userId == null || tokenRole == null || userNum == null) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null || !Objects.equals(user.getStatus(), 1)) {
            throw new BusinessException(401, "账号已失效，请重新登录");
        }
        Integer roleId = user.getRoleId();
        if (roleId == null || roleId < 0 || roleId > 2) {
            throw new BusinessException(401, "账号权限无效，请重新登录");
        }
        if (!Objects.equals(roleId, tokenRole) || !Objects.equals(user.getUserNum(), userNum)) {
            throw new BusinessException(401, "账号权限已变化，请重新登录");
        }
        AuthUser authUser = new AuthUser(user.getUserId(), user.getUserNum(), user.getUserName(), roleId);

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null) {
            boolean allowed = Arrays.stream(requireRole.value())
                    .anyMatch(role -> role == roleId);
            if (!allowed) {
                throw new BusinessException(403, "无权限执行该操作");
            }
        }
        UserContext.set(authUser);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
