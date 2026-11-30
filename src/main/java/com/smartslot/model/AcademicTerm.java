package com.smartslot.model;

import com.smartslot.model.enums.TermStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class AcademicTerm {
    private Long id;
    private String academicYear;
    private String termName;
    private LocalDate startDate;
    private LocalDate endDate;
    private TermStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public String getAcademicYear() { return academicYear; } public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }
    public String getTermName() { return termName; } public void setTermName(String termName) { this.termName = termName; }
    public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; } public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public TermStatus getStatus() { return status; } public void setStatus(TermStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; } public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; } public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
