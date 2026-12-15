package com.sams;

import com.sams.common.BusinessException;
import com.sams.controller.ScoreController;
import com.sams.security.RequireRole;
import com.sams.dto.ScoreBatch;
import com.sams.dto.ScoreBatch.Change;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScoreBatchTest {
    private final StudentMapper students = mock(StudentMapper.class);
    private final CourseMapper courses = mock(CourseMapper.class);
    private final ScoreMapper scores = mock(ScoreMapper.class);
    private final CurrentUserHelper teacher = mock(CurrentUserHelper.class);
    private final ScoreServiceImpl service = new ScoreServiceImpl(students, courses, teacher);
    private final BigDecimal old = new BigDecimal("75.00");

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "baseMapper", scores);
        UserContext.set(new AuthUser(1, "T1", "王老师", 1));
        when(teacher.teacherNameOrThrow()).thenReturn("王老师");
        Course course = new Course();
        course.setCourseTeacher("王老师");
        course.setCourseName("数学");
        when(courses.selectList(any())).thenReturn(List.of(course));
        Student first = new Student();
        first.setStuNum("01");
        Student second = new Student();
        second.setStuNum("02");
        when(students.selectList(any())).thenReturn(List.of(first, second));
        Score existing = new Score();
        existing.setScoreId(12);
        existing.setStuNum("01");
        existing.setScoreGrade(old);
        when(scores.selectList(any())).thenReturn(List.of(existing));
    }

    @AfterEach
    void clear() { UserContext.clear(); }

    @Test
    void rosterIncludesUngradedStudents() {
        var rows = service.roster("数学", "一班");
        assertEquals(2, rows.size());
        assertEquals(old, rows.get(0).scoreGrade());
        assertNull(rows.get(1).scoreGrade());
    }

    @Test
    void mixesUpdatesAndNewZeroGrade() {
        verifyMixedSave();
    }

    private void verifyMixedSave() {
        when(scores.insert(any(Score.class))).thenReturn(1);
        when(scores.updateById(any(Score.class))).thenReturn(1);
        service.saveBatchScores(new ScoreBatch("数学", "一班", List.of(
                new Change("01", BigDecimal.valueOf(75), BigDecimal.valueOf(100)),
                new Change("02", null, BigDecimal.ZERO))));
        verify(scores).insert(argThat((Score s) -> "02".equals(s.getStuNum()) && s.getScoreGrade().signum() == 0));
        verify(scores).updateById(argThat((Score s) -> s.getScoreId() == 12 && s.getScoreGrade().intValue() == 100));
    }

    @Test
    void batchEndpointsAllowTeachersAndAdminsOnly() throws NoSuchMethodException {
        var roster = ScoreController.class.getMethod("roster", String.class, String.class);
        var save = ScoreController.class.getMethod("saveBatchScores", ScoreBatch.class);
        for (var method : List.of(roster, save)) {
            assertArrayEquals(new int[]{1, 2}, method.getAnnotation(RequireRole.class).value());
        }
    }

    @Test
    void adminCanReadAndSaveWithoutTeacherProfile() {
        UserContext.set(new AuthUser(2, "A1", "管理员", 2));
        assertEquals(2, service.roster("数学", "一班").size());
        verifyMixedSave();
        verifyNoInteractions(teacher);
    }

    @Test
    void rejectsOtherTeacher() {
        when(teacher.teacherNameOrThrow()).thenReturn("李老师");
        assertThrows(BusinessException.class, () -> service.roster("数学", "一班"));
        assertThrows(BusinessException.class, () -> save(new Change("01", old, BigDecimal.TEN)));
        verifyNoInteractions(students, scores);
    }

    @Test
    void rejectsStaleGradesAndWrongClass() {
        assertThrows(BusinessException.class, () -> save(new Change("01", null, BigDecimal.ONE)));
        assertThrows(BusinessException.class, () -> save(new Change("01", BigDecimal.ZERO, BigDecimal.ONE)));
        assertThrows(BusinessException.class, () -> save(new Change("02", old, BigDecimal.ONE)));
        assertThrows(BusinessException.class, () -> save(new Change("03", null, BigDecimal.ONE)));
    }

    @Test
    void rejectsInvalidGradesAndDuplicateStudents() {
        for (String grade : List.of("-1", "100.01", "98.567")) {
            assertThrows(BusinessException.class, () -> save(new Change("01", old, new BigDecimal(grade))));
        }
        Change same = new Change("01", old, old);
        assertThrows(BusinessException.class, () -> save(same, same));
    }

    private void save(Change... changes) {
        service.saveBatchScores(new ScoreBatch("数学", "一班", List.of(changes)));
    }
}
