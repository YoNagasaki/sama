package com.sams.dto;

import lombok.Data;

import java.util.List;

@Data
public class StatisticsVO {

    private ScoreSummary summary;

    private List<DistributionItem> distribution;

    private List<CourseStat> courseStats;

    private List<ClassStat> classStats;

    private List<StudentTotalStat> studentTotals;
}
