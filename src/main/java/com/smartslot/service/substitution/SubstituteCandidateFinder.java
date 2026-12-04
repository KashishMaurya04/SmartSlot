package com.smartslot.service.substitution;

import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Substitution;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.model.enums.SubstitutionStatus;
import com.smartslot.service.leave.AffectedSession;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * In-memory substitute eligibility and ranking for one affected session group.
 * Partial-day lab policy: a substitute must cover every period in the contiguous
 * affected block atomically — lab sessions are not split across unrelated faculty.
 */
public final class SubstituteCandidateFinder {

    private SubstituteCandidateFinder() {
    }

    public static SubstituteSearchResult find(FinderInput input) {
        Objects.requireNonNull(input, "input");
        AffectedSession session = input.affectedSession();
        if (session.entries().isEmpty()) {
            return new SubstituteSearchResult(List.of(), List.of());
        }

        Set<Long> qualified = input.qualifications().stream()
                .filter(q -> session.subjectId() == q.getSubjectId())
                .map(FacultySubject::getFacultyId)
                .collect(Collectors.toSet());

        Set<Long> slotIds = session.entries().stream()
                .map(TimetableEntry::getTimeSlotId)
                .collect(Collectors.toSet());

        Map<Long, List<FacultyAvailability>> availByFaculty = input.availability().stream()
                .collect(Collectors.groupingBy(FacultyAvailability::getFacultyId));

        Map<Long, Integer> weeklyLoad = weeklyTeachingLoad(input.baseEntries());
        Map<Long, Integer> subsOnDate = effectiveSubsOnDate(input.effectiveSubstitutions(), session.calendarDate());

        List<EligibleSubstitute> eligible = new ArrayList<>();
        List<RejectedSubstitute> rejected = new ArrayList<>();

        for (Faculty faculty : input.candidates()) {
            String code = faculty.getFacultyCode() == null ? "" : faculty.getFacultyCode();
            if (faculty.getId() == null) {
                continue;
            }
            long fid = faculty.getId();
            if (fid == input.absentFacultyId()) {
                rejected.add(new RejectedSubstitute(fid, code, "Absent faculty member."));
                continue;
            }
            if (!faculty.isActive()) {
                rejected.add(new RejectedSubstitute(fid, code, "Faculty is inactive."));
                continue;
            }
            if (!qualified.contains(fid)) {
                rejected.add(new RejectedSubstitute(fid, code, "Not qualified for subject."));
                continue;
            }
            String availReason = availabilityFailure(availByFaculty.get(fid), slotIds);
            if (availReason != null) {
                rejected.add(new RejectedSubstitute(fid, code, availReason));
                continue;
            }
            String leaveReason = approvedLeaveConflict(
                    input.approvedLeaves(), fid, session.calendarDate(), slotIds, input.slotsById());
            if (leaveReason != null) {
                rejected.add(new RejectedSubstitute(fid, code, leaveReason));
                continue;
            }
            String clashReason = timetableClash(input.baseEntries(), fid, slotIds);
            if (clashReason != null) {
                rejected.add(new RejectedSubstitute(fid, code, clashReason));
                continue;
            }
            String subClash = substitutionClash(input.effectiveSubstitutions(), fid, session.calendarDate(), slotIds);
            if (subClash != null) {
                rejected.add(new RejectedSubstitute(fid, code, subClash));
                continue;
            }

            int addPeriods = session.entries().size();
            int projected = weeklyLoad.getOrDefault(fid, 0) + addPeriods;
            Integer max = faculty.getMaxWeeklyPeriods();
            if (max != null && projected > max) {
                rejected.add(new RejectedSubstitute(
                        fid, code, "Would exceed weekly workload limit (" + projected + " > " + max + ")."));
                continue;
            }

            int remaining = max == null ? Integer.MAX_VALUE : Math.max(0, max - projected);
            boolean sameDept = Objects.equals(faculty.getDepartmentId(), input.absentDepartmentId());
            eligible.add(new EligibleSubstitute(
                    fid,
                    code,
                    faculty.getFullName(),
                    projected,
                    remaining,
                    subsOnDate.getOrDefault(fid, 0),
                    sameDept));
        }

        eligible.sort(ELIGIBLE_ORDER);
        return new SubstituteSearchResult(eligible, rejected);
    }

    private static final Comparator<EligibleSubstitute> ELIGIBLE_ORDER = Comparator
            .comparing(EligibleSubstitute::sameDepartment).reversed()
            .thenComparingInt(EligibleSubstitute::projectedWeeklyPeriods)
            .thenComparing(EligibleSubstitute::remainingCapacity, Comparator.reverseOrder())
            .thenComparingInt(EligibleSubstitute::existingSubstitutionsOnDate)
            .thenComparing(EligibleSubstitute::facultyCode, String.CASE_INSENSITIVE_ORDER);

    private static Map<Long, Integer> weeklyTeachingLoad(List<TimetableEntry> entries) {
        Map<Long, Integer> load = new HashMap<>();
        for (TimetableEntry e : entries) {
            if (e.getFacultyId() != null) {
                load.merge(e.getFacultyId(), 1, Integer::sum);
            }
        }
        return load;
    }

    private static Map<Long, Integer> effectiveSubsOnDate(List<Substitution> subs, LocalDate date) {
        Map<Long, Integer> counts = new HashMap<>();
        for (Substitution s : subs) {
            if (!date.equals(s.getSubstitutionDate())) {
                continue;
            }
            if (s.getStatus() != SubstitutionStatus.SUGGESTED && s.getStatus() != SubstitutionStatus.ACCEPTED) {
                continue;
            }
            if (s.getSubstituteFacultyId() != null) {
                counts.merge(s.getSubstituteFacultyId(), 1, Integer::sum);
            }
        }
        return counts;
    }

    private static String availabilityFailure(List<FacultyAvailability> rows, Set<Long> requiredSlotIds) {
        if (requiredSlotIds.isEmpty()) {
            return null;
        }
        Map<Long, Boolean> bySlot = new HashMap<>();
        if (rows != null) {
            for (FacultyAvailability row : rows) {
                bySlot.put(row.getTimeSlotId(), row.isAvailable());
            }
        }
        for (Long slotId : requiredSlotIds) {
            Boolean avail = bySlot.get(slotId);
            if (avail == null || !avail) {
                return "Unavailable for required period (missing or blocked availability).";
            }
        }
        return null;
    }

    private static String approvedLeaveConflict(
            List<FacultyLeave> leaves,
            long facultyId,
            LocalDate date,
            Set<Long> slotIds,
            Map<Long, TimeSlot> slotsById) {
        for (FacultyLeave leave : leaves) {
            if (leave.getFacultyId() == null || leave.getFacultyId() != facultyId) {
                continue;
            }
            if (leave.getStartDate() == null || leave.getEndDate() == null) {
                continue;
            }
            if (date.isBefore(leave.getStartDate()) || date.isAfter(leave.getEndDate())) {
                continue;
            }
            if (leave.getLeaveType() == LeaveType.FULL_DAY) {
                return "Overlapping approved full-day leave.";
            }
            if (leave.getLeaveType() == LeaveType.PARTIAL_DAY && date.equals(leave.getStartDate())) {
                TimeSlot start = slotsById.get(leave.getStartTimeSlotId());
                TimeSlot end = slotsById.get(leave.getEndTimeSlotId());
                if (start == null || end == null) {
                    return "Overlapping approved partial leave.";
                }
                for (Long slotId : slotIds) {
                    TimeSlot slot = slotsById.get(slotId);
                    if (slot == null) {
                        continue;
                    }
                    int p = slot.getPeriodNumber();
                    if (p >= start.getPeriodNumber() && p <= end.getPeriodNumber()) {
                        return "Overlapping approved partial leave.";
                    }
                }
            }
        }
        return null;
    }

    private static String timetableClash(List<TimetableEntry> baseEntries, long facultyId, Set<Long> slotIds) {
        for (TimetableEntry e : baseEntries) {
            if (facultyId == e.getFacultyId() && slotIds.contains(e.getTimeSlotId())) {
                return "Base timetable clash in same period.";
            }
        }
        return null;
    }

    private static String substitutionClash(
            List<Substitution> subs, long facultyId, LocalDate date, Set<Long> slotIds) {
        for (Substitution s : subs) {
            if (s.getSubstituteFacultyId() == null || s.getSubstituteFacultyId() != facultyId) {
                continue;
            }
            if (!date.equals(s.getSubstitutionDate())) {
                continue;
            }
            if (s.getStatus() != SubstitutionStatus.SUGGESTED && s.getStatus() != SubstitutionStatus.ACCEPTED) {
                continue;
            }
            if (slotIds.contains(s.getTimeSlotId())) {
                return "Effective substitution already assigned in same period.";
            }
        }
        return null;
    }

    public record FinderInput(
            AffectedSession affectedSession,
            long absentFacultyId,
            Long absentDepartmentId,
            List<Faculty> candidates,
            List<FacultySubject> qualifications,
            List<FacultyAvailability> availability,
            List<TimetableEntry> baseEntries,
            List<Substitution> effectiveSubstitutions,
            List<FacultyLeave> approvedLeaves,
            Map<Long, TimeSlot> slotsById) {

        public FinderInput {
            Objects.requireNonNull(affectedSession, "affectedSession");
            candidates = List.copyOf(candidates);
            qualifications = List.copyOf(qualifications);
            availability = List.copyOf(availability);
            baseEntries = List.copyOf(baseEntries);
            effectiveSubstitutions = List.copyOf(effectiveSubstitutions);
            approvedLeaves = List.copyOf(approvedLeaves);
            slotsById = Map.copyOf(slotsById);
        }
    }
}