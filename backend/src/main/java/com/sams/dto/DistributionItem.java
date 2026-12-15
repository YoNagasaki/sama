package com.sams.dto;

import lombok.Data;

/**
 * 成绩分段分布，用于 ECharts 饼图/柱状图。
 */
@Data
public class DistributionItem {

    private String name;

    private long count;
}
