package com.sams.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * 登录失败次数与账号锁定控制：连续失败 5 次锁定 10 分钟。
 */
@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;

    private static final long LOCK_MILLIS = 10 * 60 * 1000L;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();
    private final LongSupplier nowMillis;

    public LoginAttemptService() {
        this(System::currentTimeMillis);
    }

    LoginAttemptService(LongSupplier nowMillis) {
        this.nowMillis = nowMillis;
    }

    /**
     * 记录一次登录失败，返回剩余可尝试次数；返回 0 表示已触发锁定。
     */
    public int fail(String username) {
        Attempt attempt = attempts.computeIfAbsent(username, key -> new Attempt());
        synchronized (attempt) {
            long now = nowMillis.getAsLong();
            if (attempt.lockUntil > now) {
                return 0;
            }
            attempt.count++;
            if (attempt.count >= MAX_ATTEMPTS) {
                attempt.lockUntil = now + LOCK_MILLIS;
                attempt.count = 0;
                return 0;
            }
            return MAX_ATTEMPTS - attempt.count;
        }
    }

    /**
     * 返回剩余锁定毫秒数，0 表示未锁定。
     */
    public long lockRemaining(String username) {
        Attempt attempt = attempts.get(username);
        if (attempt == null) {
            return 0L;
        }
        synchronized (attempt) {
            long remaining = attempt.lockUntil - nowMillis.getAsLong();
            return Math.max(remaining, 0L);
        }
    }

    public void success(String username) {
        attempts.remove(username);
    }

    private static final class Attempt {
        private int count;
        private long lockUntil;
    }
}
