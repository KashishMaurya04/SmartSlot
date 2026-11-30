package com.smartslot.model;

import java.time.LocalDateTime;
public final class FacultySubject {
    private Long facultyId; private Long subjectId; private LocalDateTime createdAt;
    public Long getFacultyId() { return facultyId; } public void setFacultyId(Long facultyId) { this.facultyId = facultyId; }
    public Long getSubjectId() { return subjectId; } public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public LocalDateTime getCreatedAt() { return createdAt; } public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
