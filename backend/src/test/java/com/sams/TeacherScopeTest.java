package com.sams;

import com.sams.common.BusinessException;
import com.sams.controller.CourseController;
import com.sams.dto.ScoreBatch;
import com.sams.entity.Course;
import com.sams.entity.Score;
import com.sams.entity.Student;
import com.sams.entity.Teacher;
import com.sams.entity.User;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.mapper.TeacherMapper;
import com.sams.mapper.UserMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import com.sams.service.CourseService;
import com.sams.service.CurrentUserHelper;
import com.sams.service.StatisticsService;
import com.sams.service.impl.ScoreServiceImpl;
import com.sams.service.impl.TeacherServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeacherScopeTest {
    private final TeacherMapper teachers = mock(TeacherMapper.class);
    private final StudentMapper students = mock(StudentMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final CourseMapper courses = mock(CourseMapper.class);
    private final ScoreMapper scores = mock(ScoreMapper.class);
    private final CourseService courseService = mock(CourseService.class);
    private final CurrentUserHelper scope = new CurrentUserHelper(teachers);
    private final ScoreServiceImpl scoreService = new ScoreServiceImpl(students, courses, scope);
    private final StatisticsService statistics = new StatisticsService(scores, scope);
    private final CourseController courseController = new CourseController(courseService, scope);
    private final TeacherServiceImpl teacherService = new TeacherServiceImpl(users, courses, new BCryptPasswordEncoder(4));

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(scoreService, "baseMapper", scores);
        ReflectionTestUtils.setField(teacherService, "baseMapper", teachers);
        UserContext.set(new AuthUser(1, "T100", "王老师", 1));
        Teacher teacher = new Teacher();
        teacher.setTeaNum("T100");
        teacher.setTeaName("王老师");
        when(teachers.selectOne(any())).thenReturn(teacher);
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void uniqueTeacherNameKeepsOwnScope() {
        when(teachers.selectCount(any())).thenReturn(1L);
        Course course = new Course();
        course.setCourseName("数学");
        course.setCourseTeacher("王老师");
        when(courses.selectList(any())).thenReturn(List.of(course));

        assertEquals("王老师", scope.teacherNameOrThrow());
        courseController.my();
        assertEquals(0, scoreService.roster("数学", "一班").size());
        statistics.getStatistics(null, null);

        verify(courseService).listByTeacher("王老师");
        verify(scores).selectSummary("", "", "王老师");
    }

    @Test
    void missingTeacherProfileIsRejected() {
        when(teachers.selectOne(any())).thenReturn(null);

        assertTrue(assertThrows(BusinessException.class, scope::teacherNameOrThrow)
                .getMessage().contains("档案"));
        assertThrows(BusinessException.class,
                () -> scoreService.pageScores(1, 10, null, null, null, null, null, null, null));
        verifyNoInteractions(scores);
    }

    @Test
    void duplicateNameBlocksTeacherScoreCourseAndStatisticsPaths() {
        when(teachers.selectCount(any())).thenReturn(2L);
        Course course = new Course();
        course.setCourseName("数学");
        course.setCourseTeacher("王老师");
        when(courses.selectList(any())).thenReturn(List.of(course));
        when(courses.selectOne(any())).thenReturn(course);
        Student student = new Student();
        student.setStuNum("S100");
        when(students.selectOne(any())).thenReturn(student);
        Score score = new Score();
        score.setScoreId(1);
        score.setCourseName("数学");
        when(scores.selectById(1)).thenReturn(score);
        Score input = new Score();
        input.setStuNum("S100");
        input.setCourseName("数学");
        input.setScoreGrade(new BigDecimal("80"));
        ScoreBatch batch = new ScoreBatch("数学", "一班", List.of(
                new ScoreBatch.Change("S100", null, new BigDecimal("80"))));

        assertDuplicate(() -> scoreService.pageScores(1, 10, null, null, null, null, null, null, null));
        assertDuplicate(() -> scoreService.createScore(input));
        assertDuplicate(() -> scoreService.updateScore(1, input));
        assertDuplicate(() -> scoreService.roster("数学", "一班"));
        assertDuplicate(() -> scoreService.saveBatchScores(batch));
        assertDuplicate(() -> statistics.getStatistics(null, null));
        assertDuplicate(courseController::my);

        verify(scores, never()).insert(any(Score.class));
        verify(scores, never()).updateById(any(Score.class));
        verify(scores, never()).deleteById(anyInt());
        verifyNoInteractions(courseService);
    }

    @Test
    void adminCanUseScoreRosterAndStatisticsWithoutTeacherProfile() {
        UserContext.set(new AuthUser(2, "A100", "管理员", 2));
        Course course = new Course();
        course.setCourseName("数学");
        when(courses.selectList(any())).thenReturn(List.of(course));

        assertEquals(0, scoreService.roster("数学", "一班").size());
        statistics.getStatistics(null, null);

        verifyNoInteractions(teachers);
        verify(scores).selectSummary("", "", null);
    }

    @Test
    void renameCannotReassignCoursesWhenOldNameIsShared() {
        prepareTeacherRename();
        when(teachers.selectCount(any())).thenReturn(2L, 0L);

        assertTrue(assertThrows(BusinessException.class, () -> teacherService.updateTeacher(renamedTeacher()))
                .getMessage().contains("重名"));

        verify(teachers, never()).updateById(any(Teacher.class));
        verifyNoInteractions(courses);
    }

    @Test
    void renameCannotCreateNewAmbiguousTeacherName() {
        prepareTeacherRename();
        when(teachers.selectCount(any())).thenReturn(1L, 1L);

        assertTrue(assertThrows(BusinessException.class, () -> teacherService.updateTeacher(renamedTeacher()))
                .getMessage().contains("重名"));

        verify(teachers, never()).updateById(any(Teacher.class));
        verifyNoInteractions(courses);
    }

    private void prepareTeacherRename() {
        Teacher original = new Teacher();
        original.setTeaId(1);
        original.setTeaNum("T100");
        original.setTeaName("王老师");
        when(teachers.selectById(1)).thenReturn(original);
        User account = new User();
        account.setUserId(1);
        account.setUserNum("T100");
        account.setRoleId(1);
        when(users.selectOne(any())).thenReturn(account);
    }

    private Teacher renamedTeacher() {
        Teacher teacher = new Teacher();
        teacher.setTeaId(1);
        teacher.setTeaNum("T100");
        teacher.setTeaName("李老师");
        teacher.setTeaSex("女");
        teacher.setTeaAge(30);
        return teacher;
    }

    private void assertDuplicate(Runnable operation) {
        assertTrue(assertThrows(BusinessException.class, operation::run)
                .getMessage().contains("教师姓名重复"));
    }
}
