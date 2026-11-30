package com.smartslot.model;

import java.time.LocalDateTime;
public final class FacultyAvailability {
    private Long id; private Long academicTermId; private Long facultyId; private Long timeSlotId; private boolean available;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getAcademicTermId(){return academicTermId;} public void setAcademicTermId(Long academicTermId){this.academicTermId=academicTermId;}
    public Long getFacultyId(){return facultyId;} public void setFacultyId(Long facultyId){this.facultyId=facultyId;}
    public Long getTimeSlotId(){return timeSlotId;} public void setTimeSlotId(Long timeSlotId){this.timeSlotId=timeSlotId;}
    public boolean isAvailable(){return available;} public void setAvailable(boolean available){this.available=available;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
    public LocalDateTime getUpdatedAt(){return updatedAt;} public void setUpdatedAt(LocalDateTime updatedAt){this.updatedAt=updatedAt;}
}
