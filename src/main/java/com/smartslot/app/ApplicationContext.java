package com.smartslot.app;

import com.smartslot.config.AppConfig;
import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDashboardRepository;
import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcFacultyAvailabilityDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.dao.jdbc.JdbcUserDao;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.db.TransactionManager;
import com.smartslot.security.LoginThrottle;
import com.smartslot.security.PasswordHasher;
import com.smartslot.service.AcademicTermService;
import com.smartslot.service.AdminBootstrapService;
import com.smartslot.service.AuthenticationService;
import com.smartslot.service.BatchService;
import com.smartslot.service.DashboardService;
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
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.service.report.ReportingService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.util.AppClock;

/**
 * Composition root for desktop application dependencies.
 */
public final class ApplicationContext {

    private final AppConfig config;
    private final PersistenceFactory persistenceFactory;
    private final PasswordHasher passwordHasher;
    private final SessionManager sessionManager;
    private final WorkingTermContext workingTermContext;
    private final AppClock clock;
    private final AuthenticationService authenticationService;
    private final DashboardService dashboardService;
    private final AdminBootstrapService adminBootstrapService;
    private final AcademicServices academicServices;
    private final TimetableSchedulingService timetableSchedulingService;
    private final ReportingService reportingService;

    public ApplicationContext(AppConfig config) {
        this.config = config;
        this.passwordHasher = new PasswordHasher();
        this.sessionManager = new SessionManager();
        this.workingTermContext = new WorkingTermContext();
        this.clock = AppClock.system();
        if (config.isDatabaseConfigComplete()) {
            this.persistenceFactory = new PersistenceFactory(config);
            TransactionManager tm = persistenceFactory.getTransactionManager();
            JdbcDependencyDao dependencyDao = new JdbcDependencyDao();
            JdbcAcademicTermDao academicTermDao = persistenceFactory.academicTermDao();
            JdbcDepartmentDao departmentDao = persistenceFactory.departmentDao();
            JdbcFacultyDao facultyDao = persistenceFactory.facultyDao();
            JdbcSubjectDao subjectDao = persistenceFactory.subjectDao();
            JdbcBatchDao batchDao = persistenceFactory.batchDao();
            JdbcRoomDao roomDao = persistenceFactory.roomDao();
            JdbcTimeSlotDao timeSlotDao = persistenceFactory.timeSlotDao();
            JdbcFacultySubjectDao facultySubjectDao = persistenceFactory.facultySubjectDao();
            JdbcFacultyAvailabilityDao availabilityDao = persistenceFactory.facultyAvailabilityDao();
            JdbcTeachingRequirementDao teachingRequirementDao = persistenceFactory.teachingRequirementDao();

            LoginThrottle throttle = new LoginThrottle();
            this.authenticationService = new AuthenticationService(
                    tm, persistenceFactory.userDao(), passwordHasher, throttle);
            this.dashboardService = new DashboardService(
                    tm,
                    persistenceFactory.getHealthCheck(),
                    academicTermDao,
                    new JdbcDashboardRepository(),
                    workingTermContext,
                    clock);
            this.adminBootstrapService = new AdminBootstrapService(
                    tm, persistenceFactory.getHealthCheck(), new JdbcUserDao(), passwordHasher);

            AcademicTermService academicTermService = new AcademicTermService(
                    tm, sessionManager, workingTermContext, academicTermDao, dependencyDao, clock);
            DepartmentService departmentService = new DepartmentService(
                    tm, sessionManager, departmentDao, dependencyDao);
            FacultyService facultyService = new FacultyService(
                    tm, sessionManager, facultyDao, departmentDao, dependencyDao);
            SubjectService subjectService = new SubjectService(
                    tm, sessionManager, subjectDao, departmentDao, dependencyDao);
            BatchService batchService = new BatchService(
                    tm, sessionManager, batchDao, departmentDao, roomDao, dependencyDao);
            RoomService roomService = new RoomService(tm, sessionManager, roomDao, dependencyDao);
            TimeSlotService timeSlotService = new TimeSlotService(
                    tm, sessionManager, timeSlotDao, dependencyDao);
            QualificationService qualificationService = new QualificationService(
                    tm, sessionManager, facultySubjectDao, facultyDao, subjectDao, dependencyDao);
            FacultyAvailabilityService availabilityService = new FacultyAvailabilityService(
                    tm, sessionManager, availabilityDao, facultyDao, academicTermDao, timeSlotDao);
            TeachingRequirementService teachingRequirementService = new TeachingRequirementService(
                    tm, sessionManager, teachingRequirementDao, academicTermDao, batchDao, subjectDao,
                    facultyDao, facultySubjectDao, dependencyDao);
            SchedulingReadinessService readinessService = new SchedulingReadinessService(
                    tm, academicTermDao, teachingRequirementDao, batchDao, subjectDao, facultyDao,
                    facultySubjectDao, roomDao, timeSlotDao, availabilityDao, clock);
            FacultyLeaveService facultyLeaveService = new FacultyLeaveService(
                    tm,
                    sessionManager,
                    persistenceFactory.facultyLeaveDao(),
                    facultyDao,
                    timeSlotDao);
            SubstitutionService substitutionService = new SubstitutionService(
                    tm,
                    sessionManager,
                    persistenceFactory.facultyLeaveDao(),
                    persistenceFactory.substitutionDao(),
                    persistenceFactory.timetableDao(),
                    persistenceFactory.timetableEntryDao(),
                    facultyDao,
                    facultySubjectDao,
                    availabilityDao,
                    academicTermDao,
                    timeSlotDao);

            this.academicServices = new AcademicServices(
                    sessionManager,
                    workingTermContext,
                    academicTermService,
                    departmentService,
                    facultyService,
                    subjectService,
                    batchService,
                    roomService,
                    timeSlotService,
                    qualificationService,
                    availabilityService,
                    teachingRequirementService,
                    readinessService,
                    facultyLeaveService,
                    substitutionService);
            this.timetableSchedulingService = new TimetableSchedulingService(
                    tm,
                    sessionManager,
                    persistenceFactory.schedulingSnapshotRepository(),
                    academicTermService,
                    persistenceFactory.timetableDao(),
                    persistenceFactory.timetableEntryDao(),
                    persistenceFactory.solverRunDao(),
                    clock);
            this.reportingService = new ReportingService(this.academicServices, this.timetableSchedulingService);
        } else {
            this.persistenceFactory = null;
            this.authenticationService = null;
            this.dashboardService = null;
            this.adminBootstrapService = null;
            this.academicServices = null;
            this.timetableSchedulingService = null;
            this.reportingService = null;
        }
    }

    public AppConfig getConfig() {
        return config;
    }

    public boolean isDatabaseConfigured() {
        return persistenceFactory != null;
    }

    public PersistenceFactory getPersistenceFactory() {
        return persistenceFactory;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public WorkingTermContext getWorkingTermContext() {
        return workingTermContext;
    }

    public AppClock getClock() {
        return clock;
    }

    public PasswordHasher getPasswordHasher() {
        return passwordHasher;
    }

    public AuthenticationService getAuthenticationService() {
        if (authenticationService == null) {
            throw new IllegalStateException("Database configuration is incomplete.");
        }
        return authenticationService;
    }

    public DashboardService getDashboardService() {
        if (dashboardService == null) {
            throw new IllegalStateException("Database configuration is incomplete.");
        }
        return dashboardService;
    }

    public AdminBootstrapService getAdminBootstrapService() {
        if (adminBootstrapService == null) {
            throw new IllegalStateException("Database configuration is incomplete.");
        }
        return adminBootstrapService;
    }

    public AcademicServices getAcademicServices() {
        if (academicServices == null) {
            throw new IllegalStateException("Database configuration is incomplete.");
        }
        return academicServices;
    }

    public TimetableSchedulingService getTimetableSchedulingService() {
        if (timetableSchedulingService == null) {
            throw new IllegalStateException("Database configuration is incomplete.");
        }
        return timetableSchedulingService;
    }

    public ReportingService getReportingService() {
        if (reportingService == null) {
            throw new IllegalStateException("Database configuration is incomplete.");
        }
        return reportingService;
    }
}
