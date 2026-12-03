package com.smartslot.it.support;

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
import com.smartslot.db.PersistenceFactory;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.model.enums.UserRole;
import com.smartslot.service.AcademicTermService;
import com.smartslot.service.BatchService;
import com.smartslot.service.DashboardService;
import com.smartslot.service.DepartmentService;
import com.smartslot.service.FacultyAvailabilityService;
import com.smartslot.service.FacultyService;
import com.smartslot.service.QualificationService;
import com.smartslot.service.RoomService;
import com.smartslot.service.SchedulingReadinessService;
import com.smartslot.service.SubjectService;
import com.smartslot.service.TeachingRequirementService;
import com.smartslot.service.TimeSlotService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.util.AppClock;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Builds production services against a shared non-committing connection for Failsafe tests.
 */
public final class Phase4ServiceTestContext implements AutoCloseable {

    private final PersistenceFactory liveFactory;
    private final SharedRollbackConnectionProvider rollbackProvider;
    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final WorkingTermContext workingTermContext;
    private final AppClock clock;

    private final DepartmentService departmentService;
    private final AcademicTermService academicTermService;
    private final FacultyService facultyService;
    private final SubjectService subjectService;
    private final BatchService batchService;
    private final RoomService roomService;
    private final TimeSlotService timeSlotService;
    private final QualificationService qualificationService;
    private final FacultyAvailabilityService availabilityService;
    private final TeachingRequirementService teachingRequirementService;
    private final SchedulingReadinessService readinessService;
    private final DashboardService dashboardService;

    public Phase4ServiceTestContext(PersistenceFactory liveFactory, AppClock clock) {
        this.liveFactory = liveFactory;
        this.clock = clock == null ? AppClock.system() : clock;
        this.rollbackProvider = new SharedRollbackConnectionProvider(liveFactory.getDataSource());
        this.transactionManager = new TransactionManager(rollbackProvider);
        this.sessionManager = new SessionManager();
        this.workingTermContext = new WorkingTermContext();

        JdbcDependencyDao dependencyDao = new JdbcDependencyDao();
        JdbcAcademicTermDao termDao = new JdbcAcademicTermDao();
        JdbcDepartmentDao departmentDao = new JdbcDepartmentDao();
        JdbcFacultyDao facultyDao = new JdbcFacultyDao();
        JdbcSubjectDao subjectDao = new JdbcSubjectDao();
        JdbcBatchDao batchDao = new JdbcBatchDao();
        JdbcRoomDao roomDao = new JdbcRoomDao();
        JdbcTimeSlotDao timeSlotDao = new JdbcTimeSlotDao();
        JdbcFacultySubjectDao facultySubjectDao = new JdbcFacultySubjectDao();
        JdbcFacultyAvailabilityDao availabilityDao = new JdbcFacultyAvailabilityDao();
        JdbcTeachingRequirementDao requirementDao = new JdbcTeachingRequirementDao();

        this.departmentService = new DepartmentService(
                transactionManager, sessionManager, departmentDao, dependencyDao);
        this.academicTermService = new AcademicTermService(
                transactionManager, sessionManager, workingTermContext, termDao, dependencyDao, this.clock);
        this.facultyService = new FacultyService(
                transactionManager, sessionManager, facultyDao, departmentDao, dependencyDao);
        this.subjectService = new SubjectService(
                transactionManager, sessionManager, subjectDao, departmentDao, dependencyDao);
        this.batchService = new BatchService(
                transactionManager, sessionManager, batchDao, departmentDao, roomDao, dependencyDao);
        this.roomService = new RoomService(transactionManager, sessionManager, roomDao, dependencyDao);
        this.timeSlotService = new TimeSlotService(
                transactionManager, sessionManager, timeSlotDao, dependencyDao);
        this.qualificationService = new QualificationService(
                transactionManager, sessionManager, facultySubjectDao, facultyDao, subjectDao, dependencyDao);
        this.availabilityService = new FacultyAvailabilityService(
                transactionManager, sessionManager, availabilityDao, facultyDao, termDao, timeSlotDao);
        this.teachingRequirementService = new TeachingRequirementService(
                transactionManager, sessionManager, requirementDao, termDao, batchDao, subjectDao,
                facultyDao, facultySubjectDao, dependencyDao);
        this.readinessService = new SchedulingReadinessService(
                transactionManager, termDao, requirementDao, batchDao, subjectDao, facultyDao,
                facultySubjectDao, roomDao, timeSlotDao, availabilityDao, this.clock);
        this.dashboardService = new DashboardService(
                transactionManager,
                liveFactory.getHealthCheck(),
                termDao,
                new JdbcDashboardRepository(),
                workingTermContext,
                this.clock);
    }

    public void authenticateAdministrator() {
        sessionManager.establish(new AuthenticatedUser(
                0L, "it_phase4_admin", "Phase4 IT Admin", UserRole.ADMIN, Instant.now()));
    }

    public void clearSession() {
        sessionManager.clear();
    }

    public void rollbackFixtures() {
        rollbackProvider.rollbackAll();
    }

    public PersistenceFactory liveFactory() {
        return liveFactory;
    }

    public SessionManager sessions() {
        return sessionManager;
    }

    public WorkingTermContext workingTerm() {
        return workingTermContext;
    }

    public AppClock clock() {
        return clock;
    }

    public DepartmentService departments() {
        return departmentService;
    }

    public AcademicTermService terms() {
        return academicTermService;
    }

    public FacultyService faculty() {
        return facultyService;
    }

    public SubjectService subjects() {
        return subjectService;
    }

    public BatchService batches() {
        return batchService;
    }

    public RoomService rooms() {
        return roomService;
    }

    public TimeSlotService timeSlots() {
        return timeSlotService;
    }

    public QualificationService qualifications() {
        return qualificationService;
    }

    public FacultyAvailabilityService availability() {
        return availabilityService;
    }

    public TeachingRequirementService requirements() {
        return teachingRequirementService;
    }

    public SchedulingReadinessService readiness() {
        return readinessService;
    }

    public DashboardService dashboard() {
        return dashboardService;
    }

    public static AppClock fixed(LocalDate day) {
        return () -> day;
    }

    @Override
    public void close() {
        clearSession();
        workingTermContext.clear();
        rollbackProvider.close();
    }
}
