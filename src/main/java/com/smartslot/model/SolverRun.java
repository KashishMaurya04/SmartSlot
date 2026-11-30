package com.smartslot.model;

import com.smartslot.model.enums.SolverRunStatus; import java.math.BigDecimal; import java.time.LocalDateTime;
public final class SolverRun {
    private Long id; private Long academicTermId; private Long timetableId; private String algorithmName; private SolverRunStatus status;
    private LocalDateTime startedAt; private LocalDateTime finishedAt; private Long durationMs;
    private Integer scheduledSessionCount; private Integer requiredSessionCount; private Integer hardConflictCount;
    private BigDecimal qualityScore; private Long randomSeed; private String configSnapshotJson; private String diagnosticSummary;
    private LocalDateTime createdAt;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getAcademicTermId(){return academicTermId;} public void setAcademicTermId(Long v){this.academicTermId=v;}
    public Long getTimetableId(){return timetableId;} public void setTimetableId(Long v){this.timetableId=v;}
    public String getAlgorithmName(){return algorithmName;} public void setAlgorithmName(String v){this.algorithmName=v;}
    public SolverRunStatus getStatus(){return status;} public void setStatus(SolverRunStatus v){this.status=v;}
    public LocalDateTime getStartedAt(){return startedAt;} public void setStartedAt(LocalDateTime v){this.startedAt=v;}
    public LocalDateTime getFinishedAt(){return finishedAt;} public void setFinishedAt(LocalDateTime v){this.finishedAt=v;}
    public Long getDurationMs(){return durationMs;} public void setDurationMs(Long v){this.durationMs=v;}
    public Integer getScheduledSessionCount(){return scheduledSessionCount;} public void setScheduledSessionCount(Integer v){this.scheduledSessionCount=v;}
    public Integer getRequiredSessionCount(){return requiredSessionCount;} public void setRequiredSessionCount(Integer v){this.requiredSessionCount=v;}
    public Integer getHardConflictCount(){return hardConflictCount;} public void setHardConflictCount(Integer v){this.hardConflictCount=v;}
    public BigDecimal getQualityScore(){return qualityScore;} public void setQualityScore(BigDecimal v){this.qualityScore=v;}
    public Long getRandomSeed(){return randomSeed;} public void setRandomSeed(Long v){this.randomSeed=v;}
    public String getConfigSnapshotJson(){return configSnapshotJson;} public void setConfigSnapshotJson(String v){this.configSnapshotJson=v;}
    public String getDiagnosticSummary(){return diagnosticSummary;} public void setDiagnosticSummary(String v){this.diagnosticSummary=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
}
