package com.sams.service;

import com.sams.dto.StatisticsVO;
import com.sams.mapper.ScoreMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 成绩统计：平均分、及格率、最高/最低分、分段分布、课程/班级/学生总成绩。
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final ScoreMapper scoreMapper;

    private final CurrentUserHelper currentUserHelper;

    public StatisticsVO getStatistics(String className, String courseName) {
        String teacherName = null;
        AuthUser current = UserContext.get();
        if (current != null && Objects.equals(current.getRoleId(), 1)) {
            teacherName = currentUserHelper.teacherNameOrThrow();
        }
        String clazz = className == null ? "" : className.trim();
        String course = courseName == null ? "" : courseName.trim();

        StatisticsVO vo = new StatisticsVO();
        vo.setSummary(scoreMapper.selectSummary(clazz, course, teacherName));
        vo.setDistribution(scoreMapper.selectDistribution(clazz, course, teacherName));
        vo.setCourseStats(scoreMapper.selectCourseStats(clazz, course, teacherName));
        vo.setClassStats(scoreMapper.selectClassStats(clazz, course, teacherName));
        vo.setStudentTotals(scoreMapper.selectStudentTotals(clazz, course, teacherName));
        return vo;
    }
}
