package com.sams.dto;

import lombok.Data;

/**
 * 学生总成绩统计（参考原项目“学生总成绩”功能）。
 */
@Data
public class StudentTotalStat {

    private String stuNum;

    private String stuName;

    private String stuClass;

    private double totalScore;

    private double avgScore;

    private double minScore;
    private long courseCount;
}
