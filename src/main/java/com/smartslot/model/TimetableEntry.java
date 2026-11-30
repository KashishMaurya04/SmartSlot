package com.smartslot.model;

import java.time.LocalDateTime;
public final class TimetableEntry {
    private Long id; private Long academicTermId; private Long timetableId; private Long teachingRequirementId;
    private Long batchId; private Long subjectId; private Long facultyId; private Long roomId; private Long timeSlotId;
    private String sessionGroupId; private int periodOffset; private LocalDateTime createdAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getAcademicTermId(){return academicTermId;} public void setAcademicTermId(Long v){this.academicTermId=v;}
    public Long getTimetableId(){return timetableId;} public void setTimetableId(Long v){this.timetableId=v;}
    public Long getTeachingRequirementId(){return teachingRequirementId;} public void setTeachingRequirementId(Long v){this.teachingRequirementId=v;}
    public Long getBatchId(){return batchId;} public void setBatchId(Long v){this.batchId=v;}
    public Long getSubjectId(){return subjectId;} public void setSubjectId(Long v){this.subjectId=v;}
    public Long getFacultyId(){return facultyId;} public void setFacultyId(Long v){this.facultyId=v;}
    public Long getRoomId(){return roomId;} public void setRoomId(Long v){this.roomId=v;}
    public Long getTimeSlotId(){return timeSlotId;} public void setTimeSlotId(Long v){this.timeSlotId=v;}
    public String getSessionGroupId(){return sessionGroupId;} public void setSessionGroupId(String v){this.sessionGroupId=v;}
    public int getPeriodOffset(){return periodOffset;} public void setPeriodOffset(int v){this.periodOffset=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
}
