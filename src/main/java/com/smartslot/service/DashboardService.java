package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcDashboardRepository;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.DashboardSnapshot;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class DashboardService {

    private final TransactionManager transactionManager;
    private final DatabaseHealthCheck healthCheck;
    private final JdbcAcademicTermDao academicTermDao;
    private final JdbcDashboardRepository dashboardRepository;

    public DashboardService(
            TransactionManager transactionManager,
            DatabaseHealthCheck healthCheck,
            JdbcAcademicTermDao academicTermDao,
            JdbcDashboardRepository dashboardRepository) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.healthCheck = Objects.requireNonNull(healthCheck);
        this.academicTermDao = Objects.requireNonNull(academicTermDao);
        this.dashboardRepository = Objects.requireNonNull(dashboardRepository);
    }

    public DashboardSnapshot loadDashboard() {
        DatabaseHealthCheck.DatabaseHealthReport health = healthCheck.check();
        if (!health.isHealthy()) {
            return unhealthy(health);
        }

        return transactionManager.executeInTransaction(connection -> {
            AcademicTerm selected = resolveSelectedTerm(connection);
            Long termId = selected == null ? null : selected.getId();
            boolean endedWarning = selected != null
                    && selected.getEndDate() != null
                    && selected.getEndDate().isBefore(LocalDate.now());

            int teachingRequirements = 0;
            int weeklyTotal = 0;
            List<DashboardSnapshot.BatchDemand> demands = List.of();
            if (termId != null) {
                teachingRequirements = dashboardRepository.countActiveTeachingRequirements(connection, termId);
                demands = dashboardRepository.weeklyDemandByBatch(connection, termId);
                weeklyTotal = demands.stream().mapToInt(DashboardSnapshot.BatchDemand::weeklyOccupiedPeriods).sum();
            }

            return new DashboardSnapshot(
                    true,
                    "Connected to " + health.databaseName() + " as " + health.authenticatedAccount(),
                    health.authenticatedAccount(),
                    health.databaseName(),
                    dashboardRepository.countDepartments(connection),
                    dashboardRepository.countActiveFaculty(connection),
                    dashboardRepository.countActiveSubjects(connection),
                    dashboardRepository.countActiveBatches(connection),
                    dashboardRepository.countActiveRooms(connection),
                    dashboardRepository.countTeachingSlots(connection),
                    dashboardRepository.countFacultyQualifications(connection),
                    dashboardRepository.countFacultyAvailability(connection),
                    dashboardRepository.countTimetables(connection),
                    dashboardRepository.countActiveTimetables(connection),
                    dashboardRepository.countLeavesByStatus(connection, "APPROVED"),
                    dashboardRepository.countLeavesByStatus(connection, "PENDING"),
                    termId,
                    selected == null ? null : selected.getAcademicYear(),
                    selected == null ? null : selected.getTermName(),
                    selected == null ? null : selected.getStartDate(),
                    selected == null ? null : selected.getEndDate(),
                    selected == null ? null : selected.getStatus(),
                    endedWarning,
                    teachingRequirements,
                    weeklyTotal,
                    demands);
        });
    }

    private AcademicTerm resolveSelectedTerm(java.sql.Connection connection) throws java.sql.SQLException {
        List<AcademicTerm> active = academicTermDao.findActive(connection);
        Optional<AcademicTerm> preferred = active.stream()
                .filter(t -> "2026-2027".equals(t.getAcademicYear()) && "Semester I".equals(t.getTermName()))
                .findFirst();
        if (preferred.isPresent()) {
            return preferred.get();
        }
        if (!active.isEmpty()) {
            return active.getFirst();
        }
        List<AcademicTerm> all = academicTermDao.findAll(connection);
        return all.isEmpty() ? null : all.getFirst();
    }

    private static DashboardSnapshot unhealthy(DatabaseHealthCheck.DatabaseHealthReport health) {
        return new DashboardSnapshot(
                false,
                "Database unavailable or unhealthy",
                health.authenticatedAccount(),
                health.databaseName(),
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                null, null, null, null, null, null, false, 0, 0, List.of());
    }
}
