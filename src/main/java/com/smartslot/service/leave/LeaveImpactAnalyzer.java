package com.smartslot.service.leave;

import com.smartslot.model.FacultyLeave;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.LeaveType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure analysis of timetable sessions affected by a faculty leave.
 * Calendar dates are matched to recurring slots via ISO weekday (1=Monday … 7=Sunday).
 */
public final class LeaveImpactAnalyzer {

    private LeaveImpactAnalyzer() {
    }

    public static LeaveImpactReport analyzeForDate(
            FacultyLeave leave,
            List<TimetableEntry> timetableEntries,
            Map<Long, TimeSlot> slotsById,
            LocalDate analysisDate) {
        Objects.requireNonNull(analysisDate, "analysisDate");
        return analyzeRange(leave, timetableEntries, slotsById, analysisDate, analysisDate);
    }

    public static LeaveImpactReport analyzeRange(
            FacultyLeave leave,
            List<TimetableEntry> timetableEntries,
            Map<Long, TimeSlot> slotsById,
            LocalDate rangeStart,
            LocalDate rangeEnd) {
        Objects.requireNonNull(leave, "leave");
        Objects.requireNonNull(timetableEntries, "timetableEntries");
        Objects.requireNonNull(slotsById, "slotsById");
        Objects.requireNonNull(rangeStart, "rangeStart");
        Objects.requireNonNull(rangeEnd, "rangeEnd");
        if (rangeStart.isAfter(rangeEnd)) {
            throw new IllegalArgumentException("rangeStart must be on or before rangeEnd.");
        }
        if (leave.getFacultyId() == null) {
            return new LeaveImpactReport(leave, List.of());
        }

        LocalDate leaveStart = leave.getStartDate();
        LocalDate leaveEnd = leave.getEndDate();
        if (leaveStart == null || leaveEnd == null) {
            return new LeaveImpactReport(leave, List.of());
        }

        LocalDate from = max(leaveStart, rangeStart);
        LocalDate to = min(leaveEnd, rangeEnd);
        if (from.isAfter(to)) {
            return new LeaveImpactReport(leave, List.of());
        }

        List<AffectedSession> sessions = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            sessions.addAll(sessionsOnDate(leave, timetableEntries, slotsById, date));
        }
        return new LeaveImpactReport(leave, sessions);
    }

    private static List<AffectedSession> sessionsOnDate(
            FacultyLeave leave,
            List<TimetableEntry> entries,
            Map<Long, TimeSlot> slotsById,
            LocalDate date) {
        int isoWeekday = date.getDayOfWeek().getValue();
        Map<String, List<TimetableEntry>> byGroup = new LinkedHashMap<>();

        for (TimetableEntry entry : entries) {
            if (!leave.getFacultyId().equals(entry.getFacultyId())) {
                continue;
            }
            String groupId = entry.getSessionGroupId();
            if (groupId == null || groupId.isBlank()) {
                continue;
            }
            TimeSlot slot = slotsById.get(entry.getTimeSlotId());
            if (slot == null || !slot.isTeachingSlot() || !slot.isActive()) {
                continue;
            }
            if (slot.getWeekday() != isoWeekday) {
                continue;
            }
            if (!isSlotCoveredByLeave(leave, slotsById, date, slot)) {
                continue;
            }
            byGroup.computeIfAbsent(groupId, k -> new ArrayList<>()).add(entry);
        }

        List<AffectedSession> result = new ArrayList<>();
        for (Map.Entry<String, List<TimetableEntry>> e : byGroup.entrySet()) {
            List<TimetableEntry> groupEntries = e.getValue();
            groupEntries.sort(Comparator.comparingInt(TimetableEntry::getPeriodOffset));
            TimetableEntry first = groupEntries.getFirst();
            result.add(new AffectedSession(
                    date,
                    e.getKey(),
                    first.getSubjectId(),
                    first.getBatchId(),
                    groupEntries));
        }
        result.sort(Comparator.comparing(AffectedSession::calendarDate)
                .thenComparing(AffectedSession::sessionGroupId));
        return result;
    }

    private static boolean isSlotCoveredByLeave(
            FacultyLeave leave, Map<Long, TimeSlot> slotsById, LocalDate date, TimeSlot slot) {
        if (leave.getLeaveType() == LeaveType.FULL_DAY) {
            return true;
        }
        if (leave.getLeaveType() != LeaveType.PARTIAL_DAY) {
            return false;
        }
        if (!date.equals(leave.getStartDate())) {
            return false;
        }
        TimeSlot start = slotsById.get(leave.getStartTimeSlotId());
        TimeSlot end = slotsById.get(leave.getEndTimeSlotId());
        if (start == null || end == null) {
            return false;
        }
        if (slot.getWeekday() != start.getWeekday()) {
            return false;
        }
        int period = slot.getPeriodNumber();
        return period >= start.getPeriodNumber() && period <= end.getPeriodNumber();
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }
}