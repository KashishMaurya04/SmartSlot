package com.smartslot.model;

import com.smartslot.model.enums.RoomType; import java.time.LocalDateTime;
public final class TeachingRequirement {
    private Long id; private Long academicTermId; private Long batchId; private Long subjectId; private Long assignedFacultyId;
    private int sessionsPerWeek; private int periodsPerSession; private RoomType requiredRoomType; private int priority; private boolean active;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getAcademicTermId(){return academicTermId;} public void setAcademicTermId(Long v){this.academicTermId=v;}
    public Long getBatchId(){return batchId;} public void setBatchId(Long v){this.batchId=v;}
    public Long getSubjectId(){return subjectId;} public void setSubjectId(Long v){this.subjectId=v;}
    public Long getAssignedFacultyId(){return assignedFacultyId;} public void setAssignedFacultyId(Long v){this.assignedFacultyId=v;}
    public int getSessionsPerWeek(){return sessionsPerWeek;} public void setSessionsPerWeek(int v){this.sessionsPerWeek=v;}
    public int getPeriodsPerSession(){return periodsPerSession;} public void setPeriodsPerSession(int v){this.periodsPerSession=v;}
    public RoomType getRequiredRoomType(){return requiredRoomType;} public void setRequiredRoomType(RoomType v){this.requiredRoomType=v;}
    public int getPriority(){return priority;} public void setPriority(int v){this.priority=v;}
    public boolean isActive(){return active;} public void setActive(boolean v){this.active=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
    public LocalDateTime getUpdatedAt(){return updatedAt;} public void setUpdatedAt(LocalDateTime v){this.updatedAt=v;}
    public int weeklyOccupiedPeriods(){return sessionsPerWeek * periodsPerSession;}
}
