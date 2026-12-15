package com.sams.dto;

import java.math.BigDecimal;
import java.util.List;

public record ScoreBatch(String courseName, String className, List<Change> changes) {
    public record Change(String stuNum, BigDecimal originalGrade, BigDecimal scoreGrade) {}
    public record Row(String stuNum, String stuName, BigDecimal scoreGrade) {}
}
