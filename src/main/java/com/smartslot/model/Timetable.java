package com.smartslot.model;

import com.smartslot.model.enums.TimetableStatus; import java.math.BigDecimal; import java.time.LocalDateTime;
public final class Timetable {
    private Long id; private Long academicTermId; private String name; private int versionNumber; private Long parentTimetableId;
    private TimetableStatus status; private BigDecimal qualityScore; private Long createdByUserId;
    private LocalDateTime createdAt; private LocalDateTime updatedAt; private Long activeTermKey;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getAcademicTermId(){return academicTermId;} public void setAcademicTermId(Long v){this.academicTermId=v;}
    public String getName(){return name;} public void setName(String v){this.name=v;}
    public int getVersionNumber(){return versionNumber;} public void setVersionNumber(int v){this.versionNumber=v;}
    public Long getParentTimetableId(){return parentTimetableId;} public void setParentTimetableId(Long v){this.parentTimetableId=v;}
    public TimetableStatus getStatus(){return status;} public void setStatus(TimetableStatus v){this.status=v;}
    public BigDecimal getQualityScore(){return qualityScore;} public void setQualityScore(BigDecimal v){this.qualityScore=v;}
    public Long getCreatedByUserId(){return createdByUserId;} public void setCreatedByUserId(Long v){this.createdByUserId=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
    public LocalDateTime getUpdatedAt(){return updatedAt;} public void setUpdatedAt(LocalDateTime v){this.updatedAt=v;}
    public Long getActiveTermKey(){return activeTermKey;} public void setActiveTermKey(Long v){this.activeTermKey=v;}
}
