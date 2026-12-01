package com.smartslot.dto;

import com.smartslot.model.enums.TermStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Institution + selected-term dashboard metrics loaded from MySQL. */
public final class DashboardSnapshot {

    private final boolean databaseHealthy;
    private final String databaseStatusMessage;
    private final String authenticatedAccount;
    private final String databaseName;

    private final int departmentCount;
    private final int facultyCount;
    private final int subjectCount;
    private final int batchCount;
    private final int roomCount;
    private final int teachingSlotCount;
    private final int facultyQualificationCount;
    private final int facultyAvailabilityCount;
    private final int timetableCount;
    private final int activeTimetableCount;
    private final int approvedLeaveCount;
    private final int pendingLeaveCount;

    private final Long selectedTermId;
    private final String academicYear;
    private final String termName;
    private final LocalDate termStart;
    private final LocalDate termEnd;
    private final TermStatus termStatus;
    private final boolean endedTermWarning;
    private final int teachingRequirementCount;
    private final int weeklyOccupiedPeriodsTotal;
    private final List<BatchDemand> batchDemands;

    public DashboardSnapshot(
            boolean databaseHealthy,
            String databaseStatusMessage,
            String authenticatedAccount,
            String databaseName,
            int departmentCount,
            int facultyCount,
            int subjectCount,
            int batchCount,
            int roomCount,
            int teachingSlotCount,
            int facultyQualificationCount,
            int facultyAvailabilityCount,
            int timetableCount,
            int activeTimetableCount,
            int approvedLeaveCount,
            int pendingLeaveCount,
            Long selectedTermId,
            String academicYear,
            String termName,
            LocalDate termStart,
            LocalDate termEnd,
            TermStatus termStatus,
            boolean endedTermWarning,
            int teachingRequirementCount,
            int weeklyOccupiedPeriodsTotal,
            List<BatchDemand> batchDemands) {
        this.databaseHealthy = databaseHealthy;
        this.databaseStatusMessage = databaseStatusMessage;
        this.authenticatedAccount = authenticatedAccount;
        this.databaseName = databaseName;
        this.departmentCount = departmentCount;
        this.facultyCount = facultyCount;
        this.subjectCount = subjectCount;
        this.batchCount = batchCount;
        this.roomCount = roomCount;
        this.teachingSlotCount = teachingSlotCount;
        this.facultyQualificationCount = facultyQualificationCount;
        this.facultyAvailabilityCount = facultyAvailabilityCount;
        this.timetableCount = timetableCount;
        this.activeTimetableCount = activeTimetableCount;
        this.approvedLeaveCount = approvedLeaveCount;
        this.pendingLeaveCount = pendingLeaveCount;
        this.selectedTermId = selectedTermId;
        this.academicYear = academicYear;
        this.termName = termName;
        this.termStart = termStart;
        this.termEnd = termEnd;
        this.termStatus = termStatus;
        this.endedTermWarning = endedTermWarning;
        this.teachingRequirementCount = teachingRequirementCount;
        this.weeklyOccupiedPeriodsTotal = weeklyOccupiedPeriodsTotal;
        this.batchDemands = List.copyOf(Objects.requireNonNull(batchDemands));
    }

    public boolean isDatabaseHealthy() { return databaseHealthy; }
    public String getDatabaseStatusMessage() { return databaseStatusMessage; }
    public String getAuthenticatedAccount() { return authenticatedAccount; }
    public String getDatabaseName() { return databaseName; }
    public int getDepartmentCount() { return departmentCount; }
    public int getFacultyCount() { return facultyCount; }
    public int getSubjectCount() { return subjectCount; }
    public int getBatchCount() { return batchCount; }
    public int getRoomCount() { return roomCount; }
    public int getTeachingSlotCount() { return teachingSlotCount; }
    public int getFacultyQualificationCount() { return facultyQualificationCount; }
    public int getFacultyAvailabilityCount() { return facultyAvailabilityCount; }
    public int getTimetableCount() { return timetableCount; }
    public int getActiveTimetableCount() { return activeTimetableCount; }
    public int getApprovedLeaveCount() { return approvedLeaveCount; }
    public int getPendingLeaveCount() { return pendingLeaveCount; }
    public Long getSelectedTermId() { return selectedTermId; }
    public String getAcademicYear() { return academicYear; }
    public String getTermName() { return termName; }
    public LocalDate getTermStart() { return termStart; }
    public LocalDate getTermEnd() { return termEnd; }
    public TermStatus getTermStatus() { return termStatus; }
    public boolean isEndedTermWarning() { return endedTermWarning; }
    public int getTeachingRequirementCount() { return teachingRequirementCount; }
    public int getWeeklyOccupiedPeriodsTotal() { return weeklyOccupiedPeriodsTotal; }
    public List<BatchDemand> getBatchDemands() { return batchDemands; }

    public record BatchDemand(String batchCode, int weeklyOccupiedPeriods) {
        public BatchDemand {
            Objects.requireNonNull(batchCode, "batchCode");
        }
    }
}
