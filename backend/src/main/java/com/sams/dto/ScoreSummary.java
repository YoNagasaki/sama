package com.sams.dto;

import lombok.Data;

/**
 * 成绩统计汇总：总分、平均分、最高分、最低分与及格率。
 */
@Data
public class ScoreSummary {

    private long total;

    private double avgScore;

    private double maxScore;

    private double minScore;

    private double passRate;
}
