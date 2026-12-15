package com.sams.dto;

import lombok.Data;

@Data
public class CourseStat {

    private String courseName;

    private long count;

    private double avgScore;

    private double maxScore;

    private double minScore;

    private double passRate;
}
