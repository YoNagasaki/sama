package com.sams;

import com.sams.common.BusinessException;
import com.sams.dto.ScoreBatch;
import com.sams.entity.Course;
import com.sams.entity.Score;
import com.sams.entity.Student;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import com.sams.service.CurrentUserHelper;
import com.sams.service.impl.ScoreServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScoreGradeTest {
    private final StudentMapper students = mock(StudentMapper.class);
    private final CourseMapper courses = mock(CourseMapper.class);
    private final ScoreMapper scores = mock(ScoreMapper.class);
    private final ScoreServiceImpl service = new ScoreServiceImpl(students, courses, mock(CurrentUserHelper.class));

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "baseMapper", scores);
        UserContext.set(new AuthUser(2, "A100", "管理员", 2));
        when(students.selectOne(any())).thenReturn(student("S100"));
        when(courses.selectList(any())).thenReturn(List.of(course()));
        when(courses.selectOne(any())).thenReturn(course());
        when(scores.insert(any(Score.class))).thenReturn(1);
        when(scores.updateById(any(Score.class))).thenReturn(1);
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    private Student student(String num) {
        Student student = new Student();
        student.setStuNum(num);
        student.setStuName("测试学生");
        student.setStuClass("测试班");
        student.setMajor("测试专业");
        return student;
    }

    private Course course() {
        Course course = new Course();
        course.setCourseName("数学");
        course.setCourseTeacher("测试教师");
        return course;
    }

    private Score score(String num, String value) {
        Score score = new Score();
        score.setScoreId(1);
        score.setStuNum(num);
        score.setCourseName("数学");
        score.setScoreGrade(new BigDecimal(value));
        return score;
    }

    private Score input(String value) {
        Score score = score("S100", "80");
        score.setScoreGrade(value == null ? null : new BigDecimal(value));
        return score;
    }

    @Test
    void singleCreateAcceptsBoundsAndTrailingZerosWithoutRounding() {
        List<String> values = List.of("0", "100", "59.99", "85.5", "85.50", "85.500", "80.000");
        for (String value : values) {
            service.createScore(input(value));
        }

        ArgumentCaptor<Score> saved = ArgumentCaptor.forClass(Score.class);
        verify(scores, org.mockito.Mockito.times(values.size())).insert(saved.capture());
        for (int i = 0; i < values.size(); i++) {
            assertEquals(0, saved.getAllValues().get(i).getScoreGrade().compareTo(new BigDecimal(values.get(i))));
            assertEquals(2, saved.getAllValues().get(i).getScoreGrade().scale());
        }
    }

    @Test
    void singleCreateRejectsMissingOutOfRangeAndExcessPrecision() {
        for (String value : List.of("-1", "100.01", "85.123")) {
            assertThrows(BusinessException.class, () -> service.createScore(input(value)));
        }
        assertThrows(BusinessException.class, () -> service.createScore(input(null)));
        verify(scores, never()).insert(any(Score.class));
    }

    @Test
    void singleUpdateUsesTheSamePrecisionRule() {
        when(scores.selectById(1)).thenReturn(score("S100", "75.00"));

        service.updateScore(1, input("85.500"));
        assertEquals("85.50", scoreGradeWritten());
        assertThrows(BusinessException.class, () -> service.updateScore(1, input("85.123")));
        verify(scores, org.mockito.Mockito.times(1)).updateById(any(Score.class));
    }

    @Test
    void batchCreateAndUpdateAcceptTrailingZeros() {
        Student second = student("S200");
        when(students.selectList(any())).thenReturn(List.of(student("S100"), second));
        when(scores.selectList(any())).thenReturn(List.of(score("S100", "75.00")));

        service.saveBatchScores(new ScoreBatch("数学", "测试班", List.of(
                new ScoreBatch.Change("S100", new BigDecimal("75.00"), new BigDecimal("85.500")),
                new ScoreBatch.Change("S200", null, new BigDecimal("0.000")))));

        verify(scores).updateById(org.mockito.ArgumentMatchers.argThat(
                (Score updated) -> updated.getScoreGrade().equals(new BigDecimal("85.50"))));
        verify(scores).insert(org.mockito.ArgumentMatchers.argThat(
                (Score saved) -> saved.getScoreGrade().equals(new BigDecimal("0.00"))));
    }

    @Test
    void batchRejectsExcessPrecisionBeforeAnyWrite() {
        when(students.selectList(any())).thenReturn(List.of(student("S100")));
        when(scores.selectList(any())).thenReturn(List.of());

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.saveBatchScores(new ScoreBatch("数学", "测试班", List.of(
                        new ScoreBatch.Change("S100", null, new BigDecimal("85.123"))))));
        assertEquals("成绩最多保留两位小数", error.getMessage());
        verify(scores, never()).insert(any(Score.class));
        verify(scores, never()).updateById(any(Score.class));
    }

    private String scoreGradeWritten() {
        ArgumentCaptor<Score> updated = ArgumentCaptor.forClass(Score.class);
        verify(scores).updateById(updated.capture());
        return updated.getValue().getScoreGrade().toPlainString();
    }
}
