package com.smartslot.model;

import java.time.LocalDateTime; import java.time.LocalTime;
public final class TimeSlot {
    private Long id; private int weekday; private int periodNumber; private LocalTime startTime; private LocalTime endTime;
    private boolean teachingSlot; private boolean active; private LocalDateTime createdAt; private LocalDateTime updatedAt;
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public int getWeekday() { return weekday; } public void setWeekday(int weekday) { this.weekday = weekday; }
    public int getPeriodNumber() { return periodNumber; } public void setPeriodNumber(int periodNumber) { this.periodNumber = periodNumber; }
    public LocalTime getStartTime() { return startTime; } public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; } public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public boolean isTeachingSlot() { return teachingSlot; } public void setTeachingSlot(boolean teachingSlot) { this.teachingSlot = teachingSlot; }
    public boolean isActive() { return active; } public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; } public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; } public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
