package com.smartslot.service.substitution;

public record EligibleSubstitute(
        long facultyId,
        String facultyCode,
        String fullName,
        int projectedWeeklyPeriods,
        int remainingCapacity,
        int existingSubstitutionsOnDate,
        boolean sameDepartment) {}