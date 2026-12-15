package com.sams.security;

import com.sams.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 令牌生成与解析（HS256）。
 */
@Component
public class JwtUtil {

    private final SecretKey key;

    private final long expireMillis;

    public JwtUtil(@Value("${sams.jwt.secret}") String secret,
                   @Value("${sams.jwt.expire-hours:12}") long expireHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireHours * 60L * 60L * 1000L;
    }

    public String createToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(user.getUserNum())
                .claim("userId", user.getUserId())
                .claim("userName", user.getUserName())
                .claim("roleId", user.getRoleId())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMillis))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
