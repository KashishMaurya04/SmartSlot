package com.smartslot.db;

import com.smartslot.config.AppConfig;
import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcFacultyAvailabilityDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultyLeaveDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.dao.jdbc.JdbcSchedulingSnapshotRepository;
import com.smartslot.dao.jdbc.JdbcSolverRunDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcSubstitutionDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.dao.jdbc.JdbcTimetableDao;
import com.smartslot.dao.jdbc.JdbcTimetableEntryDao;
import com.smartslot.dao.jdbc.JdbcUserDao;

import javax.sql.DataSource;

/**
 * Convenience wiring for JDBC persistence components.
 */
public final class PersistenceFactory {

    private final AppConfig config;
    private final DataSource dataSource;
    private final ConnectionProvider connectionProvider;
    private final TransactionManager transactionManager;
    private final DatabaseHealthCheck healthCheck;

    public PersistenceFactory(AppConfig config) {
        this.config = config.requireCompleteDatabaseConfig();
        this.dataSource = JdbcDataSourceFactory.create(this.config);
        this.connectionProvider = new DataSourceConnectionProvider(dataSource);
        this.transactionManager = new TransactionManager(connectionProvider);
        this.healthCheck = new DatabaseHealthCheck(connectionProvider);
    }

    public AppConfig getConfig() { return config; }
    public DataSource getDataSource() { return dataSource; }
    public ConnectionProvider getConnectionProvider() { return connectionProvider; }
    public TransactionManager getTransactionManager() { return transactionManager; }
    public DatabaseHealthCheck getHealthCheck() { return healthCheck; }

    public JdbcAcademicTermDao academicTermDao() { return new JdbcAcademicTermDao(); }
    public JdbcDepartmentDao departmentDao() { return new JdbcDepartmentDao(); }
    public JdbcBatchDao batchDao() { return new JdbcBatchDao(); }
    public JdbcFacultyDao facultyDao() { return new JdbcFacultyDao(); }
    public JdbcSubjectDao subjectDao() { return new JdbcSubjectDao(); }
    public JdbcRoomDao roomDao() { return new JdbcRoomDao(); }
    public JdbcTimeSlotDao timeSlotDao() { return new JdbcTimeSlotDao(); }
    public JdbcFacultySubjectDao facultySubjectDao() { return new JdbcFacultySubjectDao(); }
    public JdbcFacultyAvailabilityDao facultyAvailabilityDao() { return new JdbcFacultyAvailabilityDao(); }
    public JdbcTeachingRequirementDao teachingRequirementDao() { return new JdbcTeachingRequirementDao(); }
    public JdbcFacultyLeaveDao facultyLeaveDao() { return new JdbcFacultyLeaveDao(); }
    public JdbcUserDao userDao() { return new JdbcUserDao(); }
    public JdbcTimetableDao timetableDao() { return new JdbcTimetableDao(); }
    public JdbcTimetableEntryDao timetableEntryDao() { return new JdbcTimetableEntryDao(); }
    public JdbcSubstitutionDao substitutionDao() { return new JdbcSubstitutionDao(); }
    public JdbcSolverRunDao solverRunDao() { return new JdbcSolverRunDao(); }
    public JdbcSchedulingSnapshotRepository schedulingSnapshotRepository() { return new JdbcSchedulingSnapshotRepository(); }
}
