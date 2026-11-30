package com.smartslot.model;

import com.smartslot.model.enums.SubstitutionStatus; import java.time.LocalDate; import java.time.LocalDateTime;
public final class Substitution {
    private Long id; private Long timetableEntryId; private Long timeSlotId; private Long facultyLeaveId; private Long substituteFacultyId;
    private LocalDate substitutionDate; private SubstitutionStatus status; private String notes;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getTimetableEntryId(){return timetableEntryId;} public void setTimetableEntryId(Long v){this.timetableEntryId=v;}
    public Long getTimeSlotId(){return timeSlotId;} public void setTimeSlotId(Long v){this.timeSlotId=v;}
    public Long getFacultyLeaveId(){return facultyLeaveId;} public void setFacultyLeaveId(Long v){this.facultyLeaveId=v;}
    public Long getSubstituteFacultyId(){return substituteFacultyId;} public void setSubstituteFacultyId(Long v){this.substituteFacultyId=v;}
    public LocalDate getSubstitutionDate(){return substitutionDate;} public void setSubstitutionDate(LocalDate v){this.substitutionDate=v;}
    public SubstitutionStatus getStatus(){return status;} public void setStatus(SubstitutionStatus v){this.status=v;}
    public String getNotes(){return notes;} public void setNotes(String v){this.notes=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
    public LocalDateTime getUpdatedAt(){return updatedAt;} public void setUpdatedAt(LocalDateTime v){this.updatedAt=v;}
}
