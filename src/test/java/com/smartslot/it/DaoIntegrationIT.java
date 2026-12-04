package com.smartslot.it;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultyLeaveDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.dao.jdbc.JdbcUserDao;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.model.Department;
import com.smartslot.model.Faculty;
import com.smartslot.model.Room;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.UserAccount;
import com.smartslot.model.enums.RoomType;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.model.enums.UserRole;
import com.smartslot.model.enums.UserStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DaoIntegrationIT {

    private static PersistenceFactory factory;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(factory);
    }

    @Test
    void academicReads_resolveByBusinessKeysAndEnums() {
        IntegrationDbSupport.runInRollback(factory, connection -> {
            var terms = new JdbcAcademicTermDao().findActive(connection);
            assertFalse(terms.isEmpty());
            assertEquals(TermStatus.ACTIVE, terms.getFirst().getStatus());

            Department mca = new JdbcDepartmentDao().findByCode(connection, "MCA").orElseThrow();
            assertEquals("MCA", mca.getCode());
            assertTrue(mca.isActive());

            Faculty faculty = new JdbcFacultyDao().findByCode(connection, "FAC001").orElseThrow();
            assertEquals(mca.getId(), faculty.getDepartmentId());

            List<?> batches = new JdbcBatchDao().findByDepartmentId(connection, mca.getId());
            assertFalse(batches.isEmpty());

            Room room = new JdbcRoomDao().findByCode(connection, "CR101").orElseThrow();
            assertEquals(RoomType.CLASSROOM, room.getRoomType());
            assertTrue(room.getCapacity() > 0);

            List<TimeSlot> slots = new JdbcTimeSlotDao().findActiveTeachingSlots(connection);
            assertEquals(35, slots.size());
            assertTrue(slots.getFirst().getStartTime().isBefore(slots.getFirst().getEndTime()));

            assertEquals(17, new JdbcSubjectDao().findActive(connection).size());
            assertEquals(47, new JdbcFacultySubjectDao().findAll(connection).size());
            assertEquals(25, new JdbcTeachingRequirementDao()
                    .findActiveByTerm(connection, terms.getFirst().getId()).size());
            assertEquals(5, new JdbcFacultyLeaveDao().findAll(connection).size());
        });
    }

    @Test
    void departmentCrud_generatedKeysUpdateAndEmptyOptional_rollBack() {
        String code = "IT_" + IntegrationDbSupport.uniqueToken().substring(0, 8);
        IntegrationDbSupport.runInRollback(factory, connection -> {
            JdbcDepartmentDao dao = new JdbcDepartmentDao();
            assertTrue(dao.findByCode(connection, code).isEmpty());

            Department department = new Department();
            department.setCode(code);
            department.setName("Integration Test Dept");
            department.setActive(true);
            long id = dao.insert(connection, department);
            assertTrue(id > 0);

            Department loaded = dao.findById(connection, id).orElseThrow();
            assertEquals(code, loaded.getCode());

            loaded.setName("Integration Test Dept Updated");
            loaded.setActive(false);
            assertEquals(1, dao.update(connection, loaded));
            assertFalse(dao.findById(connection, id).orElseThrow().isActive());

            assertEquals(Optional.empty(), dao.findByCode(connection, "___missing_code___"));
        });
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    @Test
    void userDao_persistsHashedPasswordWithoutExposingItInToString() {
        String username = "it_user_" + IntegrationDbSupport.uniqueToken().substring(0, 8).toLowerCase();
        IntegrationDbSupport.runInRollback(factory, connection -> {
            UserAccount user = new UserAccount();
            user.setUsername(username);
            user.setPasswordHash("pbkdf2-test-hash-not-a-real-secret");
            user.setDisplayName("IT User");
            user.setRole(UserRole.ADMIN);
            user.setStatus(UserStatus.ACTIVE);

            long id = new JdbcUserDao().insert(connection, user);
            UserAccount loaded = new JdbcUserDao().findByUsername(connection, username).orElseThrow();
            assertEquals(id, loaded.getId());
            assertEquals("pbkdf2-test-hash-not-a-real-secret", loaded.getPasswordHash());
            assertFalse(loaded.toString().contains("pbkdf2"));
            assertFalse(loaded.toString().toLowerCase().contains("password"));
        });
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    @Test
    void maliciousLookingInput_isBoundAsDataNotSql() {
        String code = "ITX" + IntegrationDbSupport.uniqueToken().substring(0, 5);
        IntegrationDbSupport.runInRollback(factory, connection -> {
            Department department = new Department();
            department.setCode(code);
            department.setName("Safe binding probe'); DROP TABLE departments;--");
            department.setActive(true);
            long id = new JdbcDepartmentDao().insert(connection, department);
            assertTrue(new JdbcDepartmentDao().findById(connection, id).isPresent());
            assertEquals(4, IntegrationDbSupport.count(connection, "departments"));
            assertEquals(code, new JdbcDepartmentDao().findById(connection, id).orElseThrow().getCode());
        });
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }
}
