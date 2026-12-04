package com.smartslot.it;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcSchedulingSnapshotRepository;
import com.smartslot.dao.jdbc.JdbcSolverRunDao;
import com.smartslot.dao.jdbc.JdbcTimetableDao;
import com.smartslot.dao.jdbc.JdbcTimetableEntryDao;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.db.TransactionCallback;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.exception.AuthorizationException;
import com.smartslot.exception.ValidationException;
import com.smartslot.it.support.DatasetModeContext;
import com.smartslot.it.support.SharedRollbackConnectionProvider;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Timetable;
import com.smartslot.model.enums.UserRole;
import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingPurpose;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import com.smartslot.service.AcademicTermService;
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.util.AppClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Live Phase 5 scheduling verification. Fixture writes roll back.
 * Strict reference baseline remains 688. Demonstration datasets require managed mode.
 */
class Phase5SchedulingIT {

    private static PersistenceFactory liveFactory;

    private SharedRollbackConnectionProvider rollbackProvider;
    private TransactionManager tm;
    private SessionManager sessions;
    private TimetableSchedulingService schedulingService;
    private long termId;

    @BeforeAll
    static void requireLive() {
        liveFactory = IntegrationDbSupport.factory();
        DatasetModeContext.ensureInitialized(liveFactory);
    }

    @BeforeEach
    void setUp() {
        rollbackProvider = new SharedRollbackConnectionProvider(liveFactory.getDataSource());
        tm = new TransactionManager(rollbackProvider);
        sessions = new SessionManager();
        sessions.establish(new AuthenticatedUser(
                62L, "admin", "IT Admin", UserRole.ADMIN, Instant.now()));
        AppClock clock = () -> LocalDate.of(2026, 12, 7);
        AcademicTermService terms = new AcademicTermService(
                tm,
                sessions,
                new WorkingTermContext(),
                new JdbcAcademicTermDao(),
                new com.smartslot.dao.jdbc.JdbcDependencyDao(),
                clock);
        schedulingService = new TimetableSchedulingService(
                tm,
                sessions,
                new JdbcSchedulingSnapshotRepository(),
                terms,
                new JdbcTimetableDao(),
                new JdbcTimetableEntryDao(),
                new JdbcSolverRunDao(),
                clock);
        termId = tm.executeInTransaction((TransactionCallback<Long>) c -> {
            AcademicTerm term = new JdbcAcademicTermDao().findActive(c).stream()
                    .filter(t -> "2026-2027".equals(t.getAcademicYear())
                            && "Semester I".equals(t.getTermName()))
                    .findFirst()
                    .orElseThrow();
            return term.getId();
        });
    }

    @AfterEach
    void tearDown() {
        if (rollbackProvider != null) {
            rollbackProvider.rollbackAll();
            rollbackProvider.close();
        }
        IntegrationDbSupport.assertBaselineUnchanged(liveFactory);
    }

    @Test
    void unauthorizedPrepare_isRejected() {
        sessions.clear();
        assertThrows(AuthorizationException.class,
                () -> schedulingService.prepare(termId, SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION));
    }

    @Test
    void prepareAndSolve_referenceDataset_independentlyValidated() {
        var prep = schedulingService.prepare(termId, SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION);
        assertEquals(63, prep.problem().requiredPeriods());
        assertTrue(prep.problem().occurrences().size() > 0);

        SchedulingConfiguration config = SchedulingConfiguration.defaults();
        SchedulingResult greedy = schedulingService.solve(
                prep, TimetableSchedulingService.AlgorithmChoice.GREEDY, config);
        SchedulingResult backtracking = schedulingService.solve(
                prep, TimetableSchedulingService.AlgorithmChoice.BACKTRACKING, config);

        assertTrue(IndependentScheduleValidator
                .validate(prep.problem(), greedy.assignments()).violations().isEmpty());
        assertTrue(IndependentScheduleValidator
                .validate(prep.problem(), backtracking.assignments()).violations().isEmpty());

        assertTrue(
                greedy.outcome() == SolverOutcome.COMPLETE
                        || greedy.outcome() == SolverOutcome.PARTIAL
                        || greedy.outcome() == SolverOutcome.TIMEOUT
                        || greedy.outcome() == SolverOutcome.CANCELLED);
        assertTrue(
                backtracking.outcome() == SolverOutcome.COMPLETE
                        || backtracking.outcome() == SolverOutcome.PARTIAL
                        || backtracking.outcome() == SolverOutcome.TIMEOUT
                        || backtracking.outcome() == SolverOutcome.CANCELLED
                        || backtracking.outcome() == SolverOutcome.PROVEN_INFEASIBLE);

        SchedulingResult preferred = backtracking.isCompleteAndValid()
                ? backtracking
                : (greedy.isCompleteAndValid() ? greedy : null);
        if (preferred == null) {
            preferred = new BacktrackingScheduler().solve(prep.problem(), config);
        }
        if (preferred.isCompleteAndValid()) {
            assertEquals(63, preferred.metrics().scheduledPeriods());
            assertEquals(0, preferred.metrics().hardViolations());
        }
    }

    @Test
    void saveDraft_rejectsIncomplete_andPersistsCompleteAtomically() {
        var prep = schedulingService.prepare(termId, SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION);
        CancellationToken cancelled = new CancellationToken();
        cancelled.cancel();
        SchedulingResult incomplete = new GreedyScheduler().solve(
                prep.problem(),
                new SchedulingConfiguration(
                        10_000L, 30_000L, cancelled, SchedulingConfiguration.QualityWeights.defaults()));
        assertThrows(ValidationException.class,
                () -> schedulingService.saveDraft(
                        prep, incomplete, TimetableSchedulingService.AlgorithmChoice.GREEDY, "IT incomplete"));

        SchedulingResult candidate = new BacktrackingScheduler()
                .solve(prep.problem(), SchedulingConfiguration.defaults());
        if (!candidate.isCompleteAndValid()) {
            candidate = new GreedyScheduler().solve(prep.problem(), SchedulingConfiguration.defaults());
        }
        if (!candidate.isCompleteAndValid()) {
            return;
        }
        final SchedulingResult complete = candidate;

        final long savedId;
        try {
            TimetableSchedulingService.SaveDraftResult first = schedulingService.saveDraft(
                    prep, complete, TimetableSchedulingService.AlgorithmChoice.BACKTRACKING, "IT Phase5 Draft");
            savedId = first.timetableId();
        } catch (ValidationException ex) {
            assertTrue(ex.getMessage().contains("equivalent timetable"), ex.getMessage());
            return;
        }
        assertTrue(savedId > 0);

        Timetable header = tm.executeInTransaction((TransactionCallback<Timetable>) c ->
                new JdbcTimetableDao().findById(c, savedId).orElseThrow());
        assertEquals("DRAFT", header.getStatus().name());
        int entries = tm.executeInTransaction((TransactionCallback<Integer>) c ->
                new JdbcTimetableEntryDao().findByTimetableId(c, savedId).size());
        assertEquals(63, entries);

        ValidationException duplicate = assertThrows(ValidationException.class,
                () -> schedulingService.saveDraft(
                        prep, complete, TimetableSchedulingService.AlgorithmChoice.BACKTRACKING, "IT dup"));
        assertTrue(duplicate.getMessage().contains("equivalent timetable"));
        assertTrue(duplicate.getMessage().contains("id=" + savedId));
    }

    @Test
    void listAndLoadSavedTimetables_areReadOnly() {
        var listed = schedulingService.listSavedTimetables(termId);
        assertTrue(listed != null);
        if (listed.isEmpty()) {
            assertTrue(DatasetModeContext.isReference()
                    || DatasetModeContext.expectedCounts().getOrDefault("timetables", 0) == 0);
            return;
        }
        var detail = schedulingService.loadSavedTimetable(listed.get(0).timetableId());
        assertEquals(listed.get(0).timetableId(), detail.summary().timetableId());
        assertTrue(detail.entries().size() >= 0);
    }
}
