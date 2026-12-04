package com.smartslot.app;

import com.smartslot.service.AcademicTermService;
import com.smartslot.service.BatchService;
import com.smartslot.service.DepartmentService;
import com.smartslot.service.FacultyAvailabilityService;
import com.smartslot.service.FacultyLeaveService;
import com.smartslot.service.FacultyService;
import com.smartslot.service.SubstitutionService;
import com.smartslot.service.QualificationService;
import com.smartslot.service.RoomService;
import com.smartslot.service.SchedulingReadinessService;
import com.smartslot.service.SubjectService;
import com.smartslot.service.TeachingRequirementService;
import com.smartslot.service.TimeSlotService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;

import java.util.Objects;

/** Phase 4 academic management service bundle. */
public final class AcademicServices {

    private final SessionManager sessionManager;
    private final WorkingTermContext workingTermContext;
    private final AcademicTermService academicTermService;
    private final DepartmentService departmentService;
    private final FacultyService facultyService;
    private final SubjectService subjectService;
    private final BatchService batchService;
    private final RoomService roomService;
    private final TimeSlotService timeSlotService;
    private final QualificationService qualificationService;
    private final FacultyAvailabilityService facultyAvailabilityService;
    private final TeachingRequirementService teachingRequirementService;
    private final SchedulingReadinessService schedulingReadinessService;
    private final FacultyLeaveService facultyLeaveService;
    private final SubstitutionService substitutionService;

    public AcademicServices(
            SessionManager sessionManager,
            WorkingTermContext workingTermContext,
            AcademicTermService academicTermService,
            DepartmentService departmentService,
            FacultyService facultyService,
            SubjectService subjectService,
            BatchService batchService,
            RoomService roomService,
            TimeSlotService timeSlotService,
            QualificationService qualificationService,
            FacultyAvailabilityService facultyAvailabilityService,
            TeachingRequirementService teachingRequirementService,
            SchedulingReadinessService schedulingReadinessService,
            FacultyLeaveService facultyLeaveService,
            SubstitutionService substitutionService) {
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.workingTermContext = Objects.requireNonNull(workingTermContext);
        this.academicTermService = Objects.requireNonNull(academicTermService);
        this.departmentService = Objects.requireNonNull(departmentService);
        this.facultyService = Objects.requireNonNull(facultyService);
        this.subjectService = Objects.requireNonNull(subjectService);
        this.batchService = Objects.requireNonNull(batchService);
        this.roomService = Objects.requireNonNull(roomService);
        this.timeSlotService = Objects.requireNonNull(timeSlotService);
        this.qualificationService = Objects.requireNonNull(qualificationService);
        this.facultyAvailabilityService = Objects.requireNonNull(facultyAvailabilityService);
        this.teachingRequirementService = Objects.requireNonNull(teachingRequirementService);
        this.schedulingReadinessService = Objects.requireNonNull(schedulingReadinessService);
        this.facultyLeaveService = Objects.requireNonNull(facultyLeaveService);
        this.substitutionService = Objects.requireNonNull(substitutionService);
    }

    public SessionManager sessionManager() { return sessionManager; }
    public WorkingTermContext workingTermContext() { return workingTermContext; }
    public AcademicTermService academicTerms() { return academicTermService; }
    public DepartmentService departments() { return departmentService; }
    public FacultyService faculty() { return facultyService; }
    public SubjectService subjects() { return subjectService; }
    public BatchService batches() { return batchService; }
    public RoomService rooms() { return roomService; }
    public TimeSlotService timeSlots() { return timeSlotService; }
    public QualificationService qualifications() { return qualificationService; }
    public FacultyAvailabilityService availability() { return facultyAvailabilityService; }
    public TeachingRequirementService teachingRequirements() { return teachingRequirementService; }
    public SchedulingReadinessService readiness() { return schedulingReadinessService; }
    public FacultyLeaveService facultyLeaves() { return facultyLeaveService; }
    public SubstitutionService substitutions() { return substitutionService; }
}
