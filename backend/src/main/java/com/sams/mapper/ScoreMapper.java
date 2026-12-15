package com.sams.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sams.dto.ClassStat;
import com.sams.dto.CourseStat;
import com.sams.dto.DistributionItem;
import com.sams.dto.ScoreSummary;
import com.sams.dto.StudentTotalStat;
import com.sams.entity.Score;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ScoreMapper extends BaseMapper<Score> {

    ScoreSummary selectSummary(@Param("className") String className,
                               @Param("courseName") String courseName,
                               @Param("teacherName") String teacherName);

    List<DistributionItem> selectDistribution(@Param("className") String className,
                                              @Param("courseName") String courseName,
                                              @Param("teacherName") String teacherName);

    List<CourseStat> selectCourseStats(@Param("className") String className,
                                       @Param("courseName") String courseName,
                                       @Param("teacherName") String teacherName);

    List<ClassStat> selectClassStats(@Param("className") String className,
                                     @Param("courseName") String courseName,
                                     @Param("teacherName") String teacherName);

    List<StudentTotalStat> selectStudentTotals(@Param("className") String className,
                                               @Param("courseName") String courseName,
                                               @Param("teacherName") String teacherName);
}
