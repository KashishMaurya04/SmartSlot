package com.smartslot.model;

import java.time.LocalDateTime;
public final class Faculty {
    private Long id; private Long departmentId; private String facultyCode; private String fullName; private String email;
    private Integer maxWeeklyPeriods; private boolean active;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public Long getDepartmentId() { return departmentId; } public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getFacultyCode() { return facultyCode; } public void setFacultyCode(String facultyCode) { this.facultyCode = facultyCode; }
    public String getFullName() { return fullName; } public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; } public void setEmail(String email) { this.email = email; }
    public Integer getMaxWeeklyPeriods() { return maxWeeklyPeriods; } public void setMaxWeeklyPeriods(Integer maxWeeklyPeriods) { this.maxWeeklyPeriods = maxWeeklyPeriods; }
    public boolean isActive() { return active; } public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; } public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; } public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
