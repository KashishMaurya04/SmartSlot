package com.smartslot.scheduler.model;

public record QualityScoreBreakdown(
        double studentGaps,
        double facultyGaps,
        double subjectSpread,
        double dailyBalance,
        double roomUtilization,
        double flexibleFacultyBalance) {
}
