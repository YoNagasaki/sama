package com.sams.service;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoginAttemptServiceTest {
    private final AtomicLong now = new AtomicLong(1_000_000L);
    private final LoginAttemptService service = new LoginAttemptService(now::get);

    @Test
    void fifthFailureLocksForTenMinutes() {
        assertEquals(4, service.fail("student"));
        assertEquals(3, service.fail("student"));
        assertEquals(2, service.fail("student"));
        assertEquals(1, service.fail("student"));
        assertEquals(0, service.lockRemaining("student"));

        assertEquals(0, service.fail("student"));
        assertEquals(600_000, service.lockRemaining("student"));
        assertEquals(0, service.fail("student")); // 锁定期间不能再尝试
        assertEquals(600_000, service.lockRemaining("student"));
    }

    @Test
    void lockExpiresWithoutWaitingInRealTime() {
        for (int i = 0; i < 5; i++) {
            service.fail("student");
        }
        now.addAndGet(599_999);
        assertEquals(1, service.lockRemaining("student"));
        now.incrementAndGet();
        assertEquals(0, service.lockRemaining("student"));
        assertEquals(4, service.fail("student"));
    }

    @Test
    void successClearsPreviousFailures() {
        assertEquals(4, service.fail("student"));
        assertEquals(3, service.fail("student"));
        service.success("student");
        assertEquals(4, service.fail("student"));
    }

    @Test
    void eachAccountHasIndependentFailureCount() {
        assertEquals(4, service.fail("student"));
        assertEquals(3, service.fail("student"));
        assertEquals(4, service.fail("teacher"));
        assertEquals(2, service.fail("student"));
        assertEquals(3, service.fail("teacher"));
    }
}
