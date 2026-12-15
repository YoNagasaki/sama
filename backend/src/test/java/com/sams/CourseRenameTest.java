package com.sams;

import com.sams.common.BusinessException;
import com.sams.entity.Course;
import com.sams.entity.Score;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.service.impl.CourseServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CourseRenameTest {
    private final CourseMapper courses = mock(CourseMapper.class);
    private final ScoreMapper scores = mock(ScoreMapper.class);
    private final CourseServiceImpl service = new CourseServiceImpl(scores);

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "baseMapper", courses);
        when(courses.selectById(1)).thenReturn(course("旧课程", 3));
        when(courses.updateById(any(Course.class))).thenReturn(1);
    }

    private Course course(String name, int credit) {
        Course course = new Course();
        course.setCourseId(1);
        course.setCourseName(name);
        course.setCourseCredit(credit);
        course.setCourseHours(32);
        course.setCourseTeacher("王老师");
        course.setCourseDate(LocalDate.of(2026, 9, 1));
        return course;
    }

    @Test
    void renameAlsoUpdatesHistoricalScoreCourseName() {
        service.updateCourse(course("新课程", 3));

        verify(courses).updateById(any(Course.class));
        verify(scores).update(org.mockito.ArgumentMatchers.argThat(
                (Score score) -> "新课程".equals(score.getCourseName())), any());
    }

    @Test
    void creditOnlyChangeDoesNotRewriteScores() {
        service.updateCourse(course("旧课程", 4));

        verify(courses).updateById(any(Course.class));
        verify(scores, never()).update(any(), any());
    }

    @Test
    void existingCourseNameIsStillRejected() {
        Course existing = course("新课程", 3);
        existing.setCourseId(2);
        when(courses.selectOne(any(), org.mockito.ArgumentMatchers.eq(false))).thenReturn(existing);

        assertEquals("课程名称已存在",
                assertThrows(BusinessException.class, () -> service.updateCourse(course("新课程", 3))).getMessage());

        verify(courses, never()).updateById(any(Course.class));
        verify(scores, never()).update(any(), any());
    }

    @Test
    void scoreCollisionGetsClearBusinessError() {
        when(scores.update(any(), any())).thenThrow(new DuplicateKeyException("synthetic collision"));

        assertEquals("课程改名会造成重复成绩，请先人工核对",
                assertThrows(BusinessException.class, () -> service.updateCourse(course("新课程", 3))).getMessage());
    }

    @Test
    void failedCourseUpdateDoesNotAttemptScoreRewrite() {
        when(courses.updateById(any(Course.class))).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.updateCourse(course("新课程", 3)));

        verify(scores, never()).update(any(), any());
    }
}
