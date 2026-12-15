package com.sams;

import com.sams.common.BusinessException;
import com.sams.common.PageResult;
import com.sams.entity.User;
import com.sams.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfEnvironmentVariable(named = "SAMS_RUN_DB_TESTS", matches = "true")
class UserFilterDatabaseTest {
    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void setup() {
        cleanup();
        for (int i = 1; i <= 22; i++) {
            int role = i <= 12 ? 0 : i <= 20 ? 1 : 2;
            int status = i % 2;
            jdbc.update("INSERT INTO user (user_num, user_name, password, phone, role_id, status) "
                            + "VALUES (?, 'Synthetic', 'synthetic', '', ?, ?)",
                    "D02IT" + String.format("%02d", i), role, status);
        }
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM user WHERE user_num LIKE 'D02IT%'");
    }

    @Test
    void statusZeroAndOneFilterInDatabaseWithoutExposingPasswords() {
        PageResult<User> all = userService.pageUsers(1, 50, "D02IT", null, null);
        PageResult<User> enabled = userService.pageUsers(1, 50, "D02IT", null, 1);
        PageResult<User> disabled = userService.pageUsers(1, 50, "D02IT", null, 0);

        assertEquals(22, all.getTotal());
        assertEquals(11, enabled.getTotal());
        assertEquals(11, disabled.getTotal());
        enabled.getRecords().forEach(user -> {
            assertEquals(1, user.getStatus());
            assertNull(user.getPassword());
        });
        disabled.getRecords().forEach(user -> {
            assertEquals(0, user.getStatus());
            assertNull(user.getPassword());
        });
    }

    @Test
    void keywordRoleAndStatusCanBeCombined() {
        PageResult<User> result = userService.pageUsers(1, 10, "D02IT1", 1, 0);

        assertEquals(3, result.getTotal());
        result.getRecords().forEach(user -> {
            assertEquals(1, user.getRoleId());
            assertEquals(0, user.getStatus());
            assertNull(user.getPassword());
        });
    }

    @Test
    void filteredPaginationKeepsDatabaseTotal() {
        PageResult<User> first = userService.pageUsers(1, 5, "D02IT", null, 0);
        PageResult<User> second = userService.pageUsers(2, 5, "D02IT", null, 0);
        PageResult<User> third = userService.pageUsers(3, 5, "D02IT", null, 0);

        assertEquals(11, first.getTotal());
        assertEquals(11, second.getTotal());
        assertEquals(11, third.getTotal());
        assertEquals(5, first.getRecords().size());
        assertEquals(5, second.getRecords().size());
        assertEquals(1, third.getRecords().size());
        var ids = new HashSet<Integer>();
        first.getRecords().forEach(user -> ids.add(user.getUserId()));
        second.getRecords().forEach(user -> ids.add(user.getUserId()));
        third.getRecords().forEach(user -> ids.add(user.getUserId()));
        assertEquals(11, ids.size());
    }

    @Test
    void invalidStatusIsRejected() {
        assertEquals("账号状态只能为 0 或 1",
                assertThrows(BusinessException.class,
                        () -> userService.pageUsers(1, 10, null, null, 2)).getMessage());
    }
}
