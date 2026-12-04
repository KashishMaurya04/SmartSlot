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
        Long firstSlotId = slots.isEmpty() || slots.getFirst().getId() == null
                ? null
                : slots.getFirst().getId();

        if (faculty == null || !faculty.isActive() || batch == null || !batch.isActive()
                || room == null || !room.isActive()) {
            violations.add(violation(
                    ConstraintId.HC14_ACTIVE_RESOURCES,
                    "Inactive or missing resource.",
                    candidate,
                    firstSlotId));
            return violations;
        }
        if (occ.requirementId() <= 0) {
            violations.add(violation(
                    ConstraintId.HC16_ASSIGNMENT_INTEGRITY,
                    "Unknown teaching requirement reference.",
                    candidate,
                    firstSlotId));
        }
        if (problem.academicTermId() <= 0) {
            violations.add(violation(
                    ConstraintId.HC12_TERM_INTEGRITY,
                    "Scheduling problem lacks academic term identity.",
                    candidate,
                    firstSlotId));
        }
        if (occ.assignedFacultyId() != null && occ.assignedFacultyId() != candidate.facultyId()) {
            violations.add(violation(
                    ConstraintId.HC13_ASSIGNED_FACULTY,
                    "Mandatory faculty cannot be replaced.",
                    candidate,
                    firstSlotId));
        }
        if (!problem.isQualified(candidate.facultyId(), occ.subjectId())) {
            violations.add(violation(
                    ConstraintId.HC04_FACULTY_QUALIFICATION,
                    "Faculty is not qualified for the subject.",
                    candidate,
                    firstSlotId));
        }
        if (room.getRoomType() != occ.requiredRoomType()) {
            violations.add(violation(
                    ConstraintId.HC07_ROOM_COMPATIBILITY,
                    "Room type does not match requirement.",
                    candidate,
                    firstSlotId));
        }
        if (room.getCapacity() < batch.getStudentStrength()) {
            violations.add(violation(
                    ConstraintId.HC06_ROOM_CAPACITY,
                    "Room capacity is insufficient for batch strength.",
                    candidate,
                    firstSlotId));
        }
        if (slots.size() != occ.periodsPerSession()) {
            violations.add(violation(
                    ConstraintId.HC16_ASSIGNMENT_INTEGRITY,
                    "Slot count does not match session duration.",
                    candidate,
                    firstSlotId));
        }
        for (int i = 0; i < slots.size(); i++) {
            TimeSlot slot = slots.get(i);
            Long slotId = slot == null ? null : slot.getId();
            if (slot == null || slotId == null || !slot.isActive() || !slot.isTeachingSlot()) {
                violations.add(violation(
                        ConstraintId.HC15_SLOT_VALIDITY,
                        "Invalid teaching slot.",
                        candidate,
                        slotId));
                continue;
            }
            if (i > 0 && !TimeSlotOverlap.areAdjacentTeaching(slots.get(i - 1), slot)) {
                violations.add(violation(
                        ConstraintId.HC08_SESSION_CONTINUITY,
                        "Session slots are not contiguous teaching periods.",
                        candidate,
                        slotId));
                violations.add(violation(
                        ConstraintId.HC09_LUNCH_BREAK,
                        "Session crosses a non-adjacent clock gap (e.g. lunch).",
                        candidate,
                        slotId));
            }
            if (!problem.isAvailable(candidate.facultyId(), slotId)) {
                violations.add(violation(
                        ConstraintId.HC05_FACULTY_AVAILABILITY,
                        "Faculty unavailable (missing availability means unavailable).",
                        candidate,
                        slotId));
            }
            if (state.isFacultyBusy(candidate.facultyId(), slotId)) {
                violations.add(violation(
                        ConstraintId.HC01_FACULTY_COLLISION,
                        "Faculty already occupied in this slot.",
                        candidate,
                        slotId));
            }
            if (state.isBatchBusy(occ.batchId(), slotId)) {
                violations.add(violation(
                        ConstraintId.HC02_BATCH_COLLISION,
                        "Batch already occupied in this slot.",
                        candidate,
                        slotId));
            }
            if (state.isRoomBusy(candidate.roomId(), slotId)) {
                violations.add(violation(
                        ConstraintId.HC03_ROOM_COLLISION,
                        "Room already occupied in this slot.",
                        candidate,
                        slotId));
            }
        }
        Integer max = faculty.getMaxWeeklyPeriods();
        if (max != null && state.facultyLoad(candidate.facultyId()) + candidate.occupiedPeriods() > max) {
            violations.add(violation(
                    ConstraintId.HC10_FACULTY_WORKLOAD,
                    "Faculty weekly workload would be exceeded.",
                    candidate,
                    firstSlotId));
        }
        if (state.isOccurrenceScheduled(occ.identityKey())) {
            violations.add(violation(
                    ConstraintId.HC11_TEACHING_DEMAND,
                    "Occurrence already scheduled.",
                    candidate,
                    firstSlotId));
        }
        return violations;
    }

    private static ConstraintViolation violation(
            ConstraintId id,
            String message,
            ScheduledAssignment candidate,
            Long slotId) {
        SessionOccurrence occ = candidate.occurrence();
        return new ConstraintViolation(
                id,
                message,
                occ.identityKey(),
                candidate.facultyId(),
                occ.batchId(),
                candidate.roomId(),
                slotId);
    }
}
