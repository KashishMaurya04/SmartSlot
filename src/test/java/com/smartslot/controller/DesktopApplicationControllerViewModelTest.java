package com.smartslot.controller;

import com.smartslot.dto.DashboardSnapshot;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.ui.dashboard.DashboardViewModel;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class DesktopApplicationControllerViewModelTest {

  @Test
  void toViewModel_mapsWeeklyDemandKpiAndRows() {
    DashboardSnapshot snapshot =
        new DashboardSnapshot(
            true,
            "Connected",
            "smartslot_app@localhost",
            "smartslot_db",
            1,
            2,
            3,
            4,
            5,
            6,
            7,
            8,
            9,
            2,
            1,
            0,
            10L,
            "2026-2027",
            "Semester I",
            LocalDate.of(2026, 7, 1),
            LocalDate.of(2026, 12, 15),
            TermStatus.ACTIVE,
            false,
            11,
            30,
            List.of(
                new DashboardSnapshot.BatchDemand("MCA-S1-A", 18),
                new DashboardSnapshot.BatchDemand("MCA-S3-A", 12)));

    DashboardViewModel viewModel = DesktopApplicationController.toViewModel(snapshot);

    DashboardViewModel.Kpi weekly =
        viewModel.getKpis().stream()
            .filter(k -> "Weekly periods".equals(k.getTitle()))
            .findFirst()
            .orElseThrow();
    assertEquals("30", weekly.getValue());
    assertEquals(8, viewModel.getKpis().size());
    assertEquals(2, viewModel.getWeeklyDemand().size());
    assertEquals("MCA-S1-A", viewModel.getWeeklyDemand().getFirst().getBatchCode());
    assertEquals(18, viewModel.getWeeklyDemand().getFirst().getPeriods());
  }

  @Test
  void toViewModel_surfacesEndedTermWarningMessage() {
    DashboardSnapshot snapshot =
        new DashboardSnapshot(
            true,
            "Connected",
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
            "2025-2026",
            "Semester II",
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2025, 6, 1),
            TermStatus.ACTIVE,
            true,
            0,
            0,
            List.of());

    DashboardViewModel viewModel = DesktopApplicationController.toViewModel(snapshot);

    assertNotNull(viewModel.getEndedTermWarning());
    assertEquals(
        "Selected term calendar end date has passed. Administrative status is unchanged.",
        viewModel.getEndedTermWarning());
  }

  @Test
  void toViewModel_noWarningWhenTermStillOpen() {
    DashboardSnapshot snapshot =
        new DashboardSnapshot(
            true,
            "Connected",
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
            LocalDate.now(),
            LocalDate.now().plusMonths(6),
            TermStatus.ACTIVE,
            false,
            0,
            0,
            List.of());

    DashboardViewModel viewModel = DesktopApplicationController.toViewModel(snapshot);
    assertNull(viewModel.getEndedTermWarning());
  }
}