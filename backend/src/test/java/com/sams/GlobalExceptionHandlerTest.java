package com.sams;

import com.sams.common.BusinessException;
import com.sams.common.GlobalExceptionHandler;
import com.sams.controller.ScoreController;
import com.sams.entity.Score;
import com.sams.service.ScoreService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.sql.SQLIntegrityConstraintViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void duplicateScoreHasClearMessageWithoutDatabaseDetails() {
        var cause = new SQLIntegrityConstraintViolationException(
                "Duplicate entry for key 'score.uk_score_stu_course'");
        var result = handler.handleDuplicate(new DuplicateKeyException("insert failed", cause));

        assertEquals(400, result.getCode());
        assertEquals("该学生的这门课程已有成绩，请勿重复录入", result.getMessage());
        assertFalse(result.getMessage().contains("uk_score_stu_course"));
    }

    @Test
    void otherDuplicateKeysKeepExistingMessage() {
        var cause = new SQLIntegrityConstraintViolationException("Duplicate entry for key 'user.uk_user_num'");
        var result = handler.handleDuplicate(new DuplicateKeyException("insert failed", cause));

        assertEquals(400, result.getCode());
        assertEquals("数据已存在，请勿重复提交", result.getMessage());
    }

    @Test
    void businessErrorStillUsesItsOwnCodeAndMessage() {
        var result = handler.handleBusiness(new BusinessException(403, "无权限"));

        assertEquals(403, result.getCode());
        assertEquals("无权限", result.getMessage());
    }

    @Test
    void scoreApiKeepsFrontendResultFormatOnDuplicate() throws Exception {
        var service = mock(ScoreService.class);
        var cause = new SQLIntegrityConstraintViolationException(
                "Duplicate entry for key 'score.uk_score_stu_course'");
        doThrow(new DuplicateKeyException("insert failed", cause)).when(service).createScore(any(Score.class));
        var mvc = MockMvcBuilders.standaloneSetup(new ScoreController(service))
                .setControllerAdvice(handler).build();

        mvc.perform(post("/api/score").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stuNum\":\"S1\",\"courseName\":\"C1\",\"scoreGrade\":80}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("该学生的这门课程已有成绩，请勿重复录入"));
    }
}
