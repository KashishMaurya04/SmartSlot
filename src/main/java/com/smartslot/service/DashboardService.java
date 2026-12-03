package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcDashboardRepository;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.DashboardSnapshot;
import com.smartslot.model.AcademicTerm;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.util.AppClock;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class DashboardService {

    private final TransactionManager transactionManager;
    private final DatabaseHealthCheck healthCheck;
    private final JdbcAcademicTermDao academicTermDao;
    private final JdbcDashboardRepository dashboardRepository;
    private final WorkingTermContext workingTermContext;
    private final AppClock clock;

    public DashboardService(
            TransactionManager transactionManager,
            DatabaseHealthCheck healthCheck,
            JdbcAcademicTermDao academicTermDao,
            JdbcDashboardRepository dashboardRepository) {
        this(transactionManager, healthCheck, academicTermDao, dashboardRepository,
                new WorkingTermContext(), AppClock.system());
    }

    public DashboardService(
            TransactionManager transactionManager,
            DatabaseHealthCheck healthCheck,
            JdbcAcademicTermDao academicTermDao,
            JdbcDashboardRepository dashboardRepository,
            WorkingTermContext workingTermContext,
            AppClock clock) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.healthCheck = Objects.requireNonNull(healthCheck);
        this.academicTermDao = Objects.requireNonNull(academicTermDao);
        this.dashboardRepository = Objects.requireNonNull(dashboardRepository);
        this.workingTermContext = Objects.requireNonNull(workingTermContext);
        this.clock = Objects.requireNonNull(clock);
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
                    && selected.getEndDate().isBefore(clock.today());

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

    private AcademicTerm resolveSelectedTerm(java.sql.Connection connection) {
        Optional<Long> selectedId = workingTermContext.getSelectedTermId();
        if (selectedId.isPresent()) {
            Optional<AcademicTerm> selected = academicTermDao.findById(connection, selectedId.get());
            if (selected.isPresent()) {
                return selected.get();
            }
        }
        List<AcademicTerm> active = academicTermDao.findActive(connection);
        if (!active.isEmpty()) {
            AcademicTerm first = active.getFirst();
            workingTermContext.select(first.getId());
            return first;
        }
        List<AcademicTerm> all = academicTermDao.findAll(connection);
        if (all.isEmpty()) {
            return null;
        }
        AcademicTerm fallback = all.getFirst();
        workingTermContext.select(fallback.getId());
        return fallback;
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
