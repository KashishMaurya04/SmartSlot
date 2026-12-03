package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcFacultyAvailabilityDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.AvailabilityCell;
import com.smartslot.dto.AvailabilityMatrix;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.TimeSlot;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.service.support.TermEditPolicy;
import com.smartslot.session.SessionManager;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Faculty availability editor service.
 * <p>Missing row means unavailable for scheduling. Save writes only the supplied slot map
 * via targeted insert/update (never delete-all recreate).
 */
public final class FacultyAvailabilityService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcFacultyAvailabilityDao availabilityDao;
    private final JdbcFacultyDao facultyDao;
    private final JdbcAcademicTermDao academicTermDao;
    private final JdbcTimeSlotDao timeSlotDao;

    public FacultyAvailabilityService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcFacultyAvailabilityDao availabilityDao,
            JdbcFacultyDao facultyDao,
            JdbcAcademicTermDao academicTermDao,
            JdbcTimeSlotDao timeSlotDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.availabilityDao = Objects.requireNonNull(availabilityDao);
        this.facultyDao = Objects.requireNonNull(facultyDao);
        this.academicTermDao = Objects.requireNonNull(academicTermDao);
        this.timeSlotDao = Objects.requireNonNull(timeSlotDao);
    }

    public AvailabilityMatrix loadMatrix(long academicTermId, long facultyId) {
        return transactionManager.executeInTransaction(c -> {
            Faculty faculty = facultyDao.findById(c, facultyId)
                    .orElseThrow(() -> new ValidationException("Faculty was not found."));
            academicTermDao.findById(c, academicTermId)
                    .orElseThrow(() -> new ValidationException("Academic term was not found."));
            List<TimeSlot> teachingSlots = timeSlotDao.findActiveTeachingSlots(c);
            Map<Long, FacultyAvailability> existing = availabilityDao
                    .findByTermAndFaculty(c, academicTermId, facultyId)
                    .stream()
                    .collect(Collectors.toMap(FacultyAvailability::getTimeSlotId, a -> a, (a, b) -> a, LinkedHashMap::new));
            Map<Long, AvailabilityCell> cells = new LinkedHashMap<>();
            for (TimeSlot slot : teachingSlots) {
                FacultyAvailability row = existing.get(slot.getId());
                if (row == null) {
                    cells.put(slot.getId(), AvailabilityCell.MISSING);
                } else if (row.isAvailable()) {
                    cells.put(slot.getId(), AvailabilityCell.AVAILABLE);
                } else {
                    cells.put(slot.getId(), AvailabilityCell.UNAVAILABLE);
                }
            }
            return new AvailabilityMatrix(academicTermId, faculty, teachingSlots, cells);
        });
    }

    /**
     * Persist desired availability for the given teaching slots. Values are explicit booleans.
     * Slots omitted from {@code desiredBySlotId} are left unchanged.
     */
    public void saveChanges(long academicTermId, long facultyId, Map<Long, Boolean> desiredBySlotId) {
        SessionGuard.requireAdministrator(sessionManager);
        Map<Long, Boolean> desired = desiredBySlotId == null ? Map.of() : Map.copyOf(desiredBySlotId);
        transactionManager.executeInTransaction(c -> {
            AcademicTerm term = academicTermDao.findById(c, academicTermId)
                    .orElseThrow(() -> new ValidationException("Academic term was not found."));
            TermEditPolicy.requireEditable(term);
            Faculty faculty = facultyDao.findById(c, facultyId)
                    .orElseThrow(() -> new ValidationException("Faculty was not found."));
            if (!faculty.isActive()) {
                throw new ValidationException("Cannot edit availability for inactive faculty.");
            }
            Set<Long> teachingIds = timeSlotDao.findActiveTeachingSlots(c).stream()
                    .map(TimeSlot::getId)
                    .collect(Collectors.toSet());
            Map<Long, FacultyAvailability> existing = new HashMap<>();
            for (FacultyAvailability row : availabilityDao.findByTermAndFaculty(c, academicTermId, facultyId)) {
                existing.put(row.getTimeSlotId(), row);
            }
            for (Map.Entry<Long, Boolean> entry : desired.entrySet()) {
                long slotId = entry.getKey();
                boolean available = Boolean.TRUE.equals(entry.getValue());
                if (!teachingIds.contains(slotId)) {
                    throw new ValidationException(
                            "Availability can only be saved for active teaching time slots.");
                }
                FacultyAvailability current = existing.get(slotId);
                if (current == null) {
                    FacultyAvailability created = new FacultyAvailability();
                    created.setAcademicTermId(academicTermId);
                    created.setFacultyId(facultyId);
                    created.setTimeSlotId(slotId);
                    created.setAvailable(available);
                    long id = availabilityDao.insert(c, created);
                    created.setId(id);
                    existing.put(slotId, created);
                } else if (current.isAvailable() != available) {
                    if (availabilityDao.updateAvailabilityFlag(c, current.getId(), available) != 1) {
                        throw new ValidationException("Availability update failed for a time slot.");
                    }
                    current.setAvailable(available);
                }
            }
            return null;
        });
    }
}
