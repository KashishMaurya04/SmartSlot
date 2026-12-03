package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.db.MysqlAdvisoryLocks;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.service.support.TermEditPolicy;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.util.AppClock;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class AcademicTermService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final WorkingTermContext workingTermContext;
    private final JdbcAcademicTermDao academicTermDao;
    private final JdbcDependencyDao dependencyDao;
    private final AppClock clock;

    public AcademicTermService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            WorkingTermContext workingTermContext,
            JdbcAcademicTermDao academicTermDao,
            JdbcDependencyDao dependencyDao,
            AppClock clock) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.workingTermContext = Objects.requireNonNull(workingTermContext);
        this.academicTermDao = Objects.requireNonNull(academicTermDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
        this.clock = Objects.requireNonNull(clock);
    }

    public List<AcademicTerm> listAll() {
        return transactionManager.executeInTransaction(academicTermDao::findAll);
    }

    public Optional<AcademicTerm> findById(long id) {
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<Optional<AcademicTerm>>) c -> academicTermDao.findById(c, id));
    }

    public AcademicTerm resolveWorkingOrDefault() {
        return transactionManager.executeInTransaction(c -> {
            Optional<Long> selected = workingTermContext.getSelectedTermId();
            if (selected.isPresent()) {
                Optional<AcademicTerm> term = academicTermDao.findById(c, selected.get());
                if (term.isPresent()) {
                    return term.get();
                }
            }
            List<AcademicTerm> active = academicTermDao.findActive(c);
            if (!active.isEmpty()) {
                AcademicTerm first = active.getFirst();
                workingTermContext.select(first.getId());
                return first;
            }
            List<AcademicTerm> all = academicTermDao.findAll(c);
            if (all.isEmpty()) {
                return null;
            }
            AcademicTerm fallback = all.getFirst();
            workingTermContext.select(fallback.getId());
            return fallback;
        });
    }

    public void selectWorkingTerm(long termId) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            AcademicTerm term = academicTermDao.findById(c, termId)
                    .orElseThrow(() -> new ValidationException("Academic term was not found."));
            workingTermContext.select(term.getId());
            return null;
        });
    }

    public boolean isCalendarEnded(AcademicTerm term) {
        return TermEditPolicy.isCalendarEnded(term, clock);
    }

    public long create(String academicYear, String termName, LocalDate start, LocalDate end, TermStatus status) {
        SessionGuard.requireAdministrator(sessionManager);
        AcademicTerm term = buildValidated(null, academicYear, termName, start, end, status);
        try {
            return transactionManager.executeInTransaction(c -> {
                long[] idHolder = new long[1];
                if (status == TermStatus.ACTIVE) {
                    MysqlAdvisoryLocks.acquireForTransaction(c, MysqlAdvisoryLocks.ACTIVE_TERM);
                    lockAndAssertSingleActive(c, null);
                }
                idHolder[0] = academicTermDao.insert(c, term);
                return idHolder[0];
            });
        } catch (DataIntegrityException ex) {
            throw duplicateOrRethrow(ex, "An academic term with this year and name already exists.");
        }
    }

    public void update(long id, String academicYear, String termName, LocalDate start, LocalDate end, TermStatus status) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                AcademicTerm existing = academicTermDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Academic term was not found."));
                TermEditPolicy.requireEditable(existing);
                AcademicTerm updated = buildValidated(id, academicYear, termName, start, end, status);
                updated.setId(id);
                if (status == TermStatus.ACTIVE && existing.getStatus() != TermStatus.ACTIVE) {
                    MysqlAdvisoryLocks.acquireForTransaction(c, MysqlAdvisoryLocks.ACTIVE_TERM);
                    lockAndAssertSingleActive(c, id);
                }
                if (academicTermDao.update(c, updated) != 1) {
                    throw new ValidationException("Academic term could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicateOrRethrow(ex, "An academic term with this year and name already exists.");
        }
    }

    private AcademicTerm buildValidated(
            Long id,
            String academicYear,
            String termName,
            LocalDate start,
            LocalDate end,
            TermStatus status) {
        if (start == null || end == null) {
            throw new ValidationException("Start and end dates are required.");
        }
        if (end.isBefore(start)) {
            throw new ValidationException("End date must not precede start date.");
        }
        if (status == null) {
            throw new ValidationException("Term status is required.");
        }
        AcademicTerm term = new AcademicTerm();
        term.setId(id);
        term.setAcademicYear(AcademicConstraints.requireText(academicYear, "Academic year", AcademicConstraints.YEAR_MAX));
        term.setTermName(AcademicConstraints.requireText(termName, "Term name", AcademicConstraints.TERM_NAME_MAX));
        term.setStartDate(start);
        term.setEndDate(end);
        term.setStatus(status);
        return term;
    }

    private void lockAndAssertSingleActive(Connection c, Long excludingId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id FROM academic_terms WHERE status='ACTIVE' FOR UPDATE")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long otherId = rs.getLong(1);
                    if (excludingId == null || otherId != excludingId) {
                        throw new ValidationException(
                                "Only one ACTIVE academic term is allowed. Close or change the existing ACTIVE term first.");
                    }
                }
            }
        }
        // dependencyDao retained for future integrity probes
        Objects.requireNonNull(dependencyDao);
    }

    private static ValidationException duplicateOrRethrow(DataIntegrityException ex, String message) {
        String sqlState = ex.getSqlState();
        if (sqlState != null && sqlState.startsWith("23")) {
            return new ValidationException(message);
        }
        String lower = String.valueOf(ex.getMessage()).toLowerCase(Locale.ROOT);
        if (lower.contains("duplicate") || lower.contains("unique")) {
            return new ValidationException(message);
        }
        throw ex;
    }
}
