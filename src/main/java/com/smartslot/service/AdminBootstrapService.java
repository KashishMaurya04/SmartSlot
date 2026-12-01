package com.smartslot.service;

import com.smartslot.dao.UserDao;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.PersistenceException;
import com.smartslot.model.UserAccount;
import com.smartslot.model.enums.UserRole;
import com.smartslot.model.enums.UserStatus;
import com.smartslot.security.PasswordHasher;
import com.smartslot.security.PasswordPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Objects;

/**
 * First-administrator bootstrap. Not an unrestricted admin factory.
 * Uses MySQL advisory lock serialization; does not overwrite existing accounts.
 */
public final class AdminBootstrapService {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);
    private static final String ADVISORY_LOCK = "smartslot.first_admin_bootstrap";

    private final TransactionManager transactionManager;
    private final DatabaseHealthCheck healthCheck;
    private final UserDao userDao;
    private final PasswordHasher passwordHasher;

    public AdminBootstrapService(
            TransactionManager transactionManager,
            DatabaseHealthCheck healthCheck,
            UserDao userDao,
            PasswordHasher passwordHasher) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.healthCheck = Objects.requireNonNull(healthCheck);
        this.userDao = Objects.requireNonNull(userDao);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
    }

    public BootstrapResult bootstrapFirstAdministrator(
            String username,
            String displayName,
            char[] password,
            char[] confirmation,
            boolean operatorConfirmed) {
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(confirmation, "confirmation");
        try {
            if (!operatorConfirmed) {
                throw new IllegalStateException("Operator confirmation is required before bootstrap.");
            }
            PasswordPolicy.validateUsername(username);
            PasswordPolicy.validateDisplayName(displayName);
            PasswordPolicy.validate(password);
            if (password.length != confirmation.length) {
                throw new IllegalArgumentException("Password confirmation does not match.");
            }
            for (int i = 0; i < password.length; i++) {
                if (password[i] != confirmation[i]) {
                    throw new IllegalArgumentException("Password confirmation does not match.");
                }
            }

            DatabaseHealthCheck.DatabaseHealthReport health = healthCheck.check();
            if (!health.isHealthy()) {
                throw new IllegalStateException(
                        "Database health check failed for bootstrap: database="
                                + health.databaseName() + " account=" + health.authenticatedAccount());
            }
            if (!"smartslot_db".equalsIgnoreCase(health.databaseName())) {
                throw new IllegalStateException("Bootstrap refused: expected smartslot_db.");
            }

            String normalizedUsername = username.trim();
            String normalizedDisplay = displayName.trim();
            String encodedHash = passwordHasher.hash(password);

            long userId = transactionManager.executeInTransaction(
                    (com.smartslot.db.TransactionCallback<Long>) connection -> {
                        if (!tryAdvisoryLock(connection)) {
                            throw new IllegalStateException(
                                    "Another bootstrap appears to be in progress. Try again shortly.");
                        }
                        try {
                            int existing = countUsers(connection);
                            if (existing > 0) {
                                throw new IllegalStateException(
                                        "First-administrator bootstrap refused: users table already has "
                                                + existing + " account(s).");
                            }
                            UserAccount account = new UserAccount();
                            account.setUsername(normalizedUsername);
                            account.setPasswordHash(encodedHash);
                            account.setDisplayName(normalizedDisplay);
                            account.setRole(UserRole.ADMIN);
                            account.setStatus(UserStatus.ACTIVE);
                            try {
                                return userDao.insert(connection, account);
                            } catch (DataIntegrityException ex) {
                                throw new IllegalStateException(
                                        "Unable to create administrator (duplicate username or constraint).", ex);
                            }
                        } finally {
                            releaseAdvisoryLock(connection);
                        }
                    });

            log.info("First administrator created: userId={} username={}", userId, normalizedUsername);
            return new BootstrapResult(userId, normalizedUsername, normalizedDisplay);
        } finally {
            PasswordHasher.clear(password);
            PasswordHasher.clear(confirmation);
        }
    }

    private static boolean tryAdvisoryLock(Connection connection) throws java.sql.SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT GET_LOCK(?, 15)")) {
            ps.setString(1, ADVISORY_LOCK);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) == 1;
            }
        }
    }

    private static void releaseAdvisoryLock(Connection connection) {
        try (PreparedStatement ps = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            ps.setString(1, ADVISORY_LOCK);
            try (ResultSet rs = ps.executeQuery()) {
                // ignore
            }
        } catch (Exception ex) {
            log.warn("Failed to release bootstrap advisory lock: {}", ex.toString());
        }
    }

    private static int countUsers(Connection connection) throws java.sql.SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public record BootstrapResult(long userId, String username, String displayName) {
    }
}
