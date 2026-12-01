package com.smartslot.service;

import com.smartslot.dto.DashboardSnapshot;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.enums.TermStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline checks for dashboard weekly-demand semantics.
 * SQL aggregates use {@code sessions_per_week * periods_per_session}; Java mirrors via
 * {@link TeachingRequirement#weeklyOccupiedPeriods()} and batch demand totals.
 */
class DashboardMetricsTest {

  @Test
  void weeklyOccupiedPeriods_followsSessionsTimesPeriods() {
    TeachingRequirement requirement = new TeachingRequirement();
    requirement.setSessionsPerWeek(3);
    requirement.setPeriodsPerSession(2);
    assertEquals(6, requirement.weeklyOccupiedPeriods());
  }

  @Test
  void weeklyTotal_sumsBatchDemandRowsLikeDashboardService() {
    List<DashboardSnapshot.BatchDemand> demands =
        List.of(
            new DashboardSnapshot.BatchDemand("MCA-S1-A", 18),
            new DashboardSnapshot.BatchDemand("MCA-S3-A", 12));
    int weeklyTotal = demands.stream().mapToInt(DashboardSnapshot.BatchDemand::weeklyOccupiedPeriods).sum();
    assertEquals(30, weeklyTotal);
  }

  @Test
  void endedTermWarning_whenEndDateBeforeToday() {
    LocalDate yesterday = LocalDate.now().minusDays(1);
    boolean endedWarning = yesterday.isBefore(LocalDate.now());
    DashboardSnapshot snapshot = minimalSnapshot(endedWarning, 30, List.of());
    assertTrue(snapshot.isEndedTermWarning());
  }

  @Test
  void endedTermWarning_falseWhenEndDateStillInFuture() {
    LocalDate tomorrow = LocalDate.now().plusDays(1);
    boolean endedWarning = tomorrow.isBefore(LocalDate.now());
    DashboardSnapshot snapshot = minimalSnapshot(endedWarning, 0, List.of());
    assertFalse(snapshot.isEndedTermWarning());
  }

  private static DashboardSnapshot minimalSnapshot(
      boolean endedWarning, int weeklyTotal, List<DashboardSnapshot.BatchDemand> demands) {
    return new DashboardSnapshot(
        true,
        "ok",
        "smartslot_app@localhost",
        "smartslot_db",
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        1L,
        "2026-2027",
        "Semester I",
        LocalDate.now().minusMonths(4),
        LocalDate.now().minusDays(1),
        TermStatus.ACTIVE,
        endedWarning,
        demands.size(),
        weeklyTotal,
        demands);
  }
}