package com.smartslot.model;

import java.time.LocalDateTime;
public final class Batch {
    private Long id; private Long departmentId; private String code; private String name; private String programme;
    private int semester; private int studentStrength; private boolean active;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public Long getDepartmentId() { return departmentId; } public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getCode() { return code; } public void setCode(String code) { this.code = code; }
    public String getName() { return name; } public void setName(String name) { this.name = name; }
    public String getProgramme() { return programme; } public void setProgramme(String programme) { this.programme = programme; }
    public int getSemester() { return semester; } public void setSemester(int semester) { this.semester = semester; }
    public int getStudentStrength() { return studentStrength; } public void setStudentStrength(int studentStrength) { this.studentStrength = studentStrength; }
    public boolean isActive() { return active; } public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; } public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; } public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
