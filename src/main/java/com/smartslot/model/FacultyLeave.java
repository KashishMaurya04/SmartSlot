package com.smartslot.model;

import com.smartslot.model.enums.LeaveStatus; import com.smartslot.model.enums.LeaveType; import java.time.LocalDate; import java.time.LocalDateTime;
public final class FacultyLeave {
    private Long id; private Long facultyId; private LocalDate startDate; private LocalDate endDate; private LeaveType leaveType;
    private Long startTimeSlotId; private Long endTimeSlotId; private String reason; private LeaveStatus status;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getFacultyId(){return facultyId;} public void setFacultyId(Long v){this.facultyId=v;}
    public LocalDate getStartDate(){return startDate;} public void setStartDate(LocalDate v){this.startDate=v;}
    public LocalDate getEndDate(){return endDate;} public void setEndDate(LocalDate v){this.endDate=v;}
    public LeaveType getLeaveType(){return leaveType;} public void setLeaveType(LeaveType v){this.leaveType=v;}
    public Long getStartTimeSlotId(){return startTimeSlotId;} public void setStartTimeSlotId(Long v){this.startTimeSlotId=v;}
    public Long getEndTimeSlotId(){return endTimeSlotId;} public void setEndTimeSlotId(Long v){this.endTimeSlotId=v;}
    public String getReason(){return reason;} public void setReason(String v){this.reason=v;}
    public LeaveStatus getStatus(){return status;} public void setStatus(LeaveStatus v){this.status=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
    public LocalDateTime getUpdatedAt(){return updatedAt;} public void setUpdatedAt(LocalDateTime v){this.updatedAt=v;}
}
