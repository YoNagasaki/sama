package com.sams;

import com.sams.dto.StudentTotalStat;
import com.sams.mapper.ScoreMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfEnvironmentVariable(named = "SAMS_RUN_DB_TESTS", matches = "true")
@Transactional // 合成成绩随每个测试事务回滚，不接触原数据库。
class ScoreStatisticsDatabaseTest {
    private static final String CLASS_NAME = "E03IT_CLASS";

    @Autowired
    private ScoreMapper scoreMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void tiedScoresUseStudentNumberBeforeLimit() {
        for (int i = 0; i < 99; i++) {
            insertScore(String.format("E03IT%03d", i), "E03IT_A", "100.00");
        }
        for (int i = 101; i >= 99; i--) {
            insertScore(String.format("E03IT%03d", i), "E03IT_A", "50.00");
        }

        List<StudentTotalStat> ranking = scoreMapper.selectStudentTotals(CLASS_NAME, "", null);
        assertEquals(100, ranking.size());
        assertEquals("E03IT000", ranking.get(0).getStuNum());
        assertEquals("E03IT098", ranking.get(98).getStuNum());
        assertEquals("E03IT099", ranking.get(99).getStuNum());
        assertTrue(ranking.stream().noneMatch(row -> row.getStuNum().equals("E03IT100")));
    }

    @Test
    void minimumGradeDistinguishesPassingFromHighAverageAndZero() {
        assertTrue(scoreMapper.selectStudentTotals(CLASS_NAME + "_NONE", "", null).isEmpty());
        assertEquals(0, scoreMapper.selectSummary(CLASS_NAME + "_NONE", "", null).getTotal());
        insertScore("E03IT001", "E03IT_A", "90.00");
        insertScore("E03IT001", "E03IT_B", "50.00");
        insertScore("E03IT002", "E03IT_A", "60.00");
        insertScore("E03IT002", "E03IT_B", "100.00");
        insertScore("E03IT003", "E03IT_A", "0.00");

        List<StudentTotalStat> ranking = scoreMapper.selectStudentTotals(CLASS_NAME, "", null);
        StudentTotalStat mixed = ranking.stream().filter(row -> row.getStuNum().equals("E03IT001")).findFirst().orElseThrow();
        StudentTotalStat passed = ranking.stream().filter(row -> row.getStuNum().equals("E03IT002")).findFirst().orElseThrow();
        StudentTotalStat zero = ranking.stream().filter(row -> row.getStuNum().equals("E03IT003")).findFirst().orElseThrow();
        assertEquals(70, mixed.getAvgScore());
        assertEquals(50, mixed.getMinScore());
        assertEquals(60, passed.getMinScore());
        assertEquals(0, zero.getMinScore());
        assertEquals(5, scoreMapper.selectSummary(CLASS_NAME, "", null).getTotal());
        assertEquals(60, scoreMapper.selectSummary(CLASS_NAME, "", null).getPassRate());
    }

    @Test
    void minimumGradeFollowsClassCourseAndTeacherFilters() {
        insertCourse("E03IT_A", "E03IT_T");
        insertCourse("E03IT_B", "E03IT_U");
        insertScore("E03IT001", "E03IT_A", "90.00");
        insertScore("E03IT001", "E03IT_B", "50.00");

        StudentTotalStat all = scoreMapper.selectStudentTotals(CLASS_NAME, "", null).get(0);
        StudentTotalStat teacher = scoreMapper.selectStudentTotals(CLASS_NAME, "", "E03IT_T").get(0);
        StudentTotalStat course = scoreMapper.selectStudentTotals(CLASS_NAME, "E03IT_B", null).get(0);
        assertEquals(50, all.getMinScore());
        assertEquals(2, all.getCourseCount());
        assertEquals(90, teacher.getMinScore());
        assertEquals(1, teacher.getCourseCount());
        assertEquals(50, course.getMinScore());
        assertEquals(1, course.getCourseCount());
        assertTrue(scoreMapper.selectStudentTotals(CLASS_NAME, "E03IT_B", "E03IT_T").isEmpty());
    }

    private void insertCourse(String name, String teacher) {
        jdbc.update("INSERT INTO course (course_name, course_credit, course_hours, course_teacher, coursedate) "
                + "VALUES (?, 3, 60, ?, '2026-09-01')", name, teacher);
    }

    private void insertScore(String student, String course, String grade) {
        jdbc.update("INSERT INTO score (stu_num, stu_name, stu_class, course_name, score_grade, major) "
                        + "VALUES (?, '合成学生', ?, ?, ?, '测试专业')",
                student, CLASS_NAME, course, new BigDecimal(grade));
    }
}
