package com.smartslot.it;

import com.smartslot.dao.jdbc.JdbcDashboardRepository;
import com.smartslot.dao.jdbc.JdbcUserDao;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.model.UserAccount;
import com.smartslot.model.enums.UserRole;
import com.smartslot.model.enums.UserStatus;
import com.smartslot.security.PasswordHasher;
import com.smartslot.service.DashboardService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Live Phase 3 auth/dashboard verification with rollback-only user fixtures.
 * Does not execute AdminBootstrap and must not leave users behind.
 * <p>
 * Full {@code AuthenticationService.authenticate} against an uncommitted fixture is not
 * possible with connection-per-transaction DataSource semantics; hash/status checks run
 * on the fixture connection, and offline unit tests cover the service boundary.
 */
class AuthIntegrationIT {

    private static PersistenceFactory factory;
    private static PasswordHasher hasher;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(factory);
        hasher = new PasswordHasher(PasswordHasher.MIN_ITERATIONS);
    }

    @Test
    void userFixture_passwordHashRoundTrip_onSameConnection() {
        String username = "it_auth_" + IntegrationDbSupport.uniqueToken().substring(0, 8).toLowerCase();
        char[] password = "integration-pass-15".toCharArray();
        try {
            IntegrationDbSupport.runInRollback(factory, connection -> {
                UserAccount user = baseUser(username, hasher.hash(Arrays.copyOf(password, password.length)));
                long id = new JdbcUserDao().insert(connection, user);
                UserAccount loaded = new JdbcUserDao().findByUsername(connection, username).orElseThrow();
                assertEquals(id, loaded.getId());
                assertTrue(hasher.matches(Arrays.copyOf(password, password.length), loaded.getPasswordHash()));
                assertEquals(UserRole.ADMIN, loaded.getRole());
                assertEquals(UserStatus.ACTIVE, loaded.getStatus());
                assertFalse(loaded.toString().toLowerCase().contains("password"));
                assertFalse(loaded.toString().contains(loaded.getPasswordHash()));
            });
        } finally {
            PasswordHasher.clear(password);
        }
        IntegrationDbSupport.assertBaselineUnchanged(factory);
        assertEquals(1, IntegrationDbSupport.tableCounts(factory).get("users"));
    }

    @Test
    void duplicateUsername_isRejected() {
        String username = "it_dup_" + IntegrationDbSupport.uniqueToken().substring(0, 8).toLowerCase();
        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            new JdbcUserDao().insert(connection, baseUser(username, "hash-one"));
            new JdbcUserDao().insert(connection, baseUser(username, "hash-two"));
        });
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    @Test
    void disabledAccount_remainsDisabledWithValidHash() {
        String username = "it_dis_" + IntegrationDbSupport.uniqueToken().substring(0, 8).toLowerCase();
        char[] password = "disabled-account-15".toCharArray();
        try {
            IntegrationDbSupport.runInRollback(factory, connection -> {
                UserAccount user = baseUser(username, hasher.hash(Arrays.copyOf(password, password.length)));
                user.setStatus(UserStatus.DISABLED);
                new JdbcUserDao().insert(connection, user);
                UserAccount loaded = new JdbcUserDao().findByUsername(connection, username).orElseThrow();
                assertEquals(UserStatus.DISABLED, loaded.getStatus());
                assertTrue(hasher.matches(Arrays.copyOf(password, password.length), loaded.getPasswordHash()));
            });
        } finally {
            PasswordHasher.clear(password);
        }
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    @Test
    void dashboardQueries_readLiveMetricsWithoutMutatingBaseline() {
        DashboardService dashboardService = new DashboardService(
                factory.getTransactionManager(),
                factory.getHealthCheck(),
                factory.academicTermDao(),
                new JdbcDashboardRepository());
        var snapshot = dashboardService.loadDashboard();
        assertTrue(snapshot.isDatabaseHealthy());
        assertEquals(15, snapshot.getFacultyCount());
        assertEquals(17, snapshot.getSubjectCount());
        assertEquals(5, snapshot.getBatchCount());
        assertEquals(8, snapshot.getRoomCount());
        assertEquals(3, snapshot.getDepartmentCount());
        assertEquals(63, snapshot.getWeeklyOccupiedPeriodsTotal());
        assertEquals(5, snapshot.getBatchDemands().size());
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    private static UserAccount baseUser(String username, String hash) {
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPasswordHash(hash);
        user.setDisplayName("IT User");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }
}
