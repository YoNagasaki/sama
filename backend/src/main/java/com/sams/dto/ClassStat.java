package com.sams.dto;

import lombok.Data;

@Data
public class ClassStat {

    private String className;

    private long count;

    private double avgScore;

    private double passRate;
}
