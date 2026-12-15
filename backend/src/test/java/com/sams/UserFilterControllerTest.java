package com.sams;

import com.sams.common.BusinessException;
import com.sams.common.GlobalExceptionHandler;
import com.sams.common.PageResult;
import com.sams.controller.UserController;
import com.sams.entity.User;
import com.sams.security.RequireRole;
import com.sams.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserFilterControllerTest {
    private final UserService service = mock(UserService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new UserController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void statusZeroAndOtherFiltersReachService() throws Exception {
        PageResult<User> result = new PageResult<>();
        result.setRecords(List.of());
        result.setTotal(3);
        when(service.pageUsers(2, 5, "D02IT", 1, 0)).thenReturn(result);

        mvc.perform(get("/api/user/page").param("page", "2").param("size", "5")
                        .param("keyword", "D02IT").param("roleId", "1").param("status", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(3));
        verify(service).pageUsers(2, 5, "D02IT", 1, 0);
    }

    @Test
    void omittedStatusKeepsOriginalQueryAndAdminRole() throws Exception {
        when(service.pageUsers(1, 10, null, null, null)).thenReturn(new PageResult<>());

        mvc.perform(get("/api/user/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        verify(service).pageUsers(1, 10, null, null, null);
        assertArrayEquals(new int[]{2}, UserController.class.getAnnotation(RequireRole.class).value());
    }

    @Test
    void invalidStatusReturnsClearBusinessMessage() throws Exception {
        when(service.pageUsers(1, 10, null, null, 2))
                .thenThrow(new BusinessException("账号状态只能为 0 或 1"));

        mvc.perform(get("/api/user/page").param("status", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("账号状态只能为 0 或 1"));
    }
}
