package com.sams;

import com.sams.common.BusinessException;
import com.sams.entity.Course;
import com.sams.service.CourseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfEnvironmentVariable(named = "SAMS_RUN_DB_TESTS", matches = "true")
class CourseRenameDatabaseTest {
    @Autowired
    private CourseService courseService;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void setup() {
        cleanup();
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM score WHERE stu_num IN ('C03ITS1', 'C03ITS2')");
        jdbc.update("DELETE FROM course WHERE course_name IN "
                + "('C03IT_OLD', 'C03IT_NEW', 'C03IT_ORPHAN', 'C03IT_CREDIT')");
    }

    @Test
    void renameKeepsHistoricalScoresAndGrades() {
        int id = insertCourse("C03IT_OLD");
        insertScore("C03ITS1", "C03IT_OLD", "75.50");
        insertScore("C03ITS2", "C03IT_OLD", "89.00");

        courseService.updateCourse(course(id, "C03IT_NEW", 3));

        assertEquals("C03IT_NEW", courseName(id));
        assertEquals(2, countScores("C03IT_NEW"));
        assertEquals(0, countScores("C03IT_OLD"));
        assertEquals(0, grade("C03ITS1", "C03IT_NEW").compareTo(new BigDecimal("75.50")));
        assertEquals(0, grade("C03ITS2", "C03IT_NEW").compareTo(new BigDecimal("89.00")));
    }

    @Test
    void uniqueScoreCollisionRollsBackCourseAndScores() {
        int id = insertCourse("C03IT_OLD");
        insertScore("C03ITS1", "C03IT_OLD", "75.50");
        insertScore("C03ITS1", "C03IT_ORPHAN", "90.00");

        assertEquals("课程改名会造成重复成绩，请先人工核对",
                assertThrows(BusinessException.class,
                        () -> courseService.updateCourse(course(id, "C03IT_ORPHAN", 3))).getMessage());

        assertEquals("C03IT_OLD", courseName(id));
        assertEquals(1, countScores("C03IT_OLD"));
        assertEquals(1, countScores("C03IT_ORPHAN"));
        assertEquals(0, grade("C03ITS1", "C03IT_OLD").compareTo(new BigDecimal("75.50")));
    }

    @Test
    void creditChangeDoesNotRenameScores() {
        int id = insertCourse("C03IT_CREDIT");
        insertScore("C03ITS1", "C03IT_CREDIT", "80.00");

        courseService.updateCourse(course(id, "C03IT_CREDIT", 4));

        assertEquals(4, jdbc.queryForObject("SELECT course_credit FROM course WHERE course_id = ?", Integer.class, id));
        assertEquals(1, countScores("C03IT_CREDIT"));
        assertEquals(0, grade("C03ITS1", "C03IT_CREDIT").compareTo(new BigDecimal("80.00")));
    }

    private int insertCourse(String name) {
        jdbc.update("INSERT INTO course (course_name, course_credit, course_hours, course_teacher, coursedate) "
                + "VALUES (?, 3, 32, '测试教师', '2026-09-01')", name);
        return jdbc.queryForObject("SELECT course_id FROM course WHERE course_name = ?", Integer.class, name);
    }

    private void insertScore(String student, String course, String value) {
        jdbc.update("INSERT INTO score (stu_num, stu_name, stu_class, course_name, score_grade, major) "
                + "VALUES (?, '测试学生', '测试班', ?, ?, '测试专业')", student, course, new BigDecimal(value));
    }

    private Course course(int id, String name, int credit) {
        Course course = new Course();
        course.setCourseId(id);
        course.setCourseName(name);
        course.setCourseCredit(credit);
        course.setCourseHours(32);
        course.setCourseTeacher("测试教师");
        course.setCourseDate(LocalDate.of(2026, 9, 1));
        return course;
    }

    private String courseName(int id) {
        return jdbc.queryForObject("SELECT course_name FROM course WHERE course_id = ?", String.class, id);
    }

    private int countScores(String course) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM score WHERE course_name = ? AND stu_num IN "
                + "('C03ITS1', 'C03ITS2')", Integer.class, course);
    }

    private BigDecimal grade(String student, String course) {
        return jdbc.queryForObject("SELECT score_grade FROM score WHERE stu_num = ? AND course_name = ?",
                BigDecimal.class, student, course);
    }
}
