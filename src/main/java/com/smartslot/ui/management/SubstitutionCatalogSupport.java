package com.smartslot.ui.management;

import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.Timetable;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.model.enums.TimetableStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure catalog helpers for Substitutions module leave/draft selection.
 * Historical APPROVED leaves are retained for simulation — date vs today is not a filter.
 */
public final class SubstitutionCatalogSupport {

    private SubstitutionCatalogSupport() {
    }

    public static List<FacultyLeave> approvedLeavesOnly(List<FacultyLeave> leaves) {
        if (leaves == null || leaves.isEmpty()) {
            return List.of();
        }
        List<FacultyLeave> out = new ArrayList<>();
        for (FacultyLeave leave : leaves) {
            if (leave != null && leave.getStatus() == LeaveStatus.APPROVED && leave.getId() != null) {
                out.add(leave);
            }
        }
        out.sort(Comparator
                .comparing(FacultyLeave::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(FacultyLeave::getId));
        return List.copyOf(out);
    }

    public static List<Timetable> simulationEligibleTimetables(List<Timetable> timetables) {
        if (timetables == null || timetables.isEmpty()) {
            return List.of();
        }
        List<Timetable> out = new ArrayList<>();
        for (Timetable t : timetables) {
            if (t == null || t.getId() == null || t.getStatus() == null) {
                continue;
            }
            if (t.getStatus() == TimetableStatus.DRAFT || t.getStatus() == TimetableStatus.ARCHIVED) {
                out.add(t);
            }
        }
        out.sort(Comparator
                .comparingInt(Timetable::getVersionNumber).reversed()
                .thenComparing(Timetable::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        return List.copyOf(out);
    }

    public static String formatLeaveLabel(FacultyLeave leave, Faculty faculty) {
        Objects.requireNonNull(leave, "leave");
        String fac = faculty == null
                ? ("Faculty #" + leave.getFacultyId())
                : (nullToEmpty(faculty.getFacultyCode()) + " — " + nullToEmpty(faculty.getFullName()));
        String type = leave.getLeaveType() == LeaveType.PARTIAL_DAY ? "Partial day" : "Full day";
        LocalDate start = leave.getStartDate();
        LocalDate end = leave.getEndDate();
        String range;
        if (start == null) {
            range = "date unavailable";
        } else if (end == null || start.equals(end)) {
            range = start.toString();
        } else {
            range = start + " … " + end;
        }
        return fac + " · " + type + " · " + range;
    }

    public static String formatDraftLabel(Timetable timetable) {
        Objects.requireNonNull(timetable, "timetable");
        String name = timetable.getName() == null || timetable.getName().isBlank()
                ? "Timetable"
                : timetable.getName().trim();
        String verToken = "v" + timetable.getVersionNumber();
        boolean alreadyHasVersion = name.toLowerCase().contains(verToken.toLowerCase());
        String titled = alreadyHasVersion ? name : (name + " " + verToken);
        String quality = timetable.getQualityScore() == null
                ? ""
                : " · q=" + timetable.getQualityScore().toPlainString();
        return titled
                + " (" + timetable.getStatus() + ")"
                + quality
                + " · id " + timetable.getId();
    }

    public static LocalDate initialDateForLeave(FacultyLeave leave) {
        if (leave == null) {
            return null;
        }
        return leave.getStartDate() != null ? leave.getStartDate() : leave.getEndDate();
    }

    public static String validateAnalysisDate(FacultyLeave leave, LocalDate date) {
        if (leave == null) {
            return "Select an approved leave.";
        }
        if (date == null) {
            return "Enter a valid analysis date (YYYY-MM-DD).";
        }
        LocalDate start = leave.getStartDate();
        LocalDate end = leave.getEndDate();
        if (start == null || end == null) {
            return "Selected leave is missing start/end dates.";
        }
        if (date.isBefore(start) || date.isAfter(end)) {
            return "Selected date must fall within the approved leave range "
                    + start + " … " + end + ".";
        }
        if (leave.getLeaveType() == LeaveType.PARTIAL_DAY && !date.equals(start)) {
            return "Partial-day leave analysis must use the leave date " + start + ".";
        }
        return null;
    }

    public static boolean isAnalyzeSelectionComplete(
            FacultyLeave leave,
            LocalDate date,
            boolean simulationSource,
            Long draftTimetableId,
            Long workingTermId) {
        if (workingTermId == null || workingTermId <= 0L) {
            return false;
        }
        if (leave == null || leave.getStatus() != LeaveStatus.APPROVED) {
            return false;
        }
        if (validateAnalysisDate(leave, date) != null) {
            return false;
        }
        if (simulationSource && draftTimetableId == null) {
            return false;
        }
        return true;
    }

    public static FacultyLeave findLeave(List<FacultyLeave> leaves, Long id) {
        if (leaves == null || id == null) {
            return null;
        }
        for (FacultyLeave leave : leaves) {
            if (id.equals(leave.getId())) {
                return leave;
            }
        }
        return null;
    }

    public static Faculty facultyOf(Map<Long, Faculty> map, Long facultyId) {
        if (map == null || facultyId == null) {
            return null;
        }
        return map.get(facultyId);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
