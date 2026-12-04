package com.smartslot.scheduler.constraint;

import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.Room;
import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.ConstraintId;
import com.smartslot.scheduler.model.ConstraintViolation;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.service.support.TimeSlotOverlap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Hard constraint checks for candidate assignments against problem + occupancy. */
public final class HardConstraintEngine {

    private HardConstraintEngine() {
    }

    public static Optional<ConstraintViolation> firstViolation(
            SchedulingProblem problem, OccupancyState state, ScheduledAssignment candidate) {
        List<ConstraintViolation> all = evaluate(problem, state, candidate);
        return all.isEmpty() ? Optional.empty() : Optional.of(all.getFirst());
    }

    public static boolean isFeasible(
            SchedulingProblem problem, OccupancyState state, ScheduledAssignment candidate) {
        return firstViolation(problem, state, candidate).isEmpty();
    }

    public static List<ConstraintViolation> evaluate(
            SchedulingProblem problem, OccupancyState state, ScheduledAssignment candidate) {
        List<ConstraintViolation> violations = new ArrayList<>();
        SessionOccurrence occ = candidate.occurrence();
        Faculty faculty = problem.faculty(candidate.facultyId());
        Batch batch = problem.batch(occ.batchId());
        Room room = problem.room(candidate.roomId());
        List<TimeSlot> slots = candidate.slots();

        if (faculty == null || !faculty.isActive() || batch == null || !batch.isActive()
                || room == null || !room.isActive()) {
            violations.add(ConstraintViolation.of(ConstraintId.HC14_ACTIVE_RESOURCES, "Inactive or missing resource."));
            return violations;
        }
        if (occ.requirementId() <= 0) {
            violations.add(ConstraintViolation.of(ConstraintId.HC16_ASSIGNMENT_INTEGRITY,
                    "Unknown teaching requirement reference."));
        }
        // HC-12: assignments belong to the selected academic term's prepared problem universe
        if (problem.academicTermId() <= 0) {
            violations.add(ConstraintViolation.of(ConstraintId.HC12_TERM_INTEGRITY,
                    "Scheduling problem lacks academic term identity."));
        }
        if (occ.assignedFacultyId() != null && occ.assignedFacultyId() != candidate.facultyId()) {
            violations.add(ConstraintViolation.of(ConstraintId.HC13_ASSIGNED_FACULTY,
                    "Mandatory faculty cannot be replaced."));
        }
        if (!problem.isQualified(candidate.facultyId(), occ.subjectId())) {
            violations.add(ConstraintViolation.of(ConstraintId.HC04_FACULTY_QUALIFICATION,
                    "Faculty is not qualified for the subject."));
        }
        if (room.getRoomType() != occ.requiredRoomType()) {
            violations.add(ConstraintViolation.of(ConstraintId.HC07_ROOM_COMPATIBILITY,
                    "Room type does not match requirement."));
        }
        if (room.getCapacity() < batch.getStudentStrength()) {
            violations.add(ConstraintViolation.of(ConstraintId.HC06_ROOM_CAPACITY,
                    "Room capacity is insufficient for batch strength."));
        }
        if (slots.size() != occ.periodsPerSession()) {
            violations.add(ConstraintViolation.of(ConstraintId.HC16_ASSIGNMENT_INTEGRITY,
                    "Slot count does not match session duration."));
        }
        for (int i = 0; i < slots.size(); i++) {
            TimeSlot slot = slots.get(i);
            if (slot == null || slot.getId() == null || !slot.isActive() || !slot.isTeachingSlot()) {
                violations.add(ConstraintViolation.of(ConstraintId.HC15_SLOT_VALIDITY, "Invalid teaching slot."));
                continue;
            }
            if (i > 0 && !TimeSlotOverlap.areAdjacentTeaching(slots.get(i - 1), slot)) {
                violations.add(ConstraintViolation.of(ConstraintId.HC08_SESSION_CONTINUITY,
                        "Session slots are not contiguous teaching periods."));
                violations.add(ConstraintViolation.of(ConstraintId.HC09_LUNCH_BREAK,
                        "Session crosses a non-adjacent clock gap (e.g. lunch)."));
            }
            if (!problem.isAvailable(candidate.facultyId(), slot.getId())) {
                violations.add(ConstraintViolation.of(ConstraintId.HC05_FACULTY_AVAILABILITY,
                        "Faculty unavailable (missing availability means unavailable)."));
            }
            if (state.isFacultyBusy(candidate.facultyId(), slot.getId())) {
                violations.add(ConstraintViolation.of(ConstraintId.HC01_FACULTY_COLLISION,
                        "Faculty already occupied in this slot."));
            }
            if (state.isBatchBusy(occ.batchId(), slot.getId())) {
                violations.add(ConstraintViolation.of(ConstraintId.HC02_BATCH_COLLISION,
                        "Batch already occupied in this slot."));
            }
            if (state.isRoomBusy(candidate.roomId(), slot.getId())) {
                violations.add(ConstraintViolation.of(ConstraintId.HC03_ROOM_COLLISION,
                        "Room already occupied in this slot."));
            }
        }
        Integer max = faculty.getMaxWeeklyPeriods();
        if (max != null && state.facultyLoad(candidate.facultyId()) + candidate.occupiedPeriods() > max) {
            violations.add(ConstraintViolation.of(ConstraintId.HC10_FACULTY_WORKLOAD,
                    "Faculty weekly workload would be exceeded."));
        }
        if (state.isOccurrenceScheduled(occ.identityKey())) {
            violations.add(ConstraintViolation.of(ConstraintId.HC11_TEACHING_DEMAND,
                    "Occurrence already scheduled."));
        }
        return violations;
    }
}
