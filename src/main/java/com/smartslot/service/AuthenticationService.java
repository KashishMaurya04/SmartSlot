package com.smartslot.service;

import com.smartslot.dao.UserDao;
import com.smartslot.db.JdbcFailureDiagnostics;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.exception.AuthenticationException;
import com.smartslot.exception.PersistenceException;
import com.smartslot.model.UserAccount;
import com.smartslot.model.enums.UserRole;
import com.smartslot.model.enums.UserStatus;
import com.smartslot.security.LoginThrottle;
import com.smartslot.security.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Authenticates administrators against persisted PBKDF2 password hashes.
 * User-facing failures use a generic invalid-credentials message.
 */
public final class AuthenticationService {

    public static final String GENERIC_INVALID_CREDENTIALS =
            com.smartslot.db.DatabaseConnectionMessages.ADMIN_CREDENTIALS_INCORRECT;

    public static final String GENERIC_INFRASTRUCTURE_FAILURE =
            "Unable to sign in. Check configuration and try again.";

    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private final TransactionManager transactionManager;
    private final UserDao userDao;
    private final PasswordHasher passwordHasher;
    private final LoginThrottle loginThrottle;

    public AuthenticationService(
            TransactionManager transactionManager,
            UserDao userDao,
            PasswordHasher passwordHasher,
            LoginThrottle loginThrottle) {
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.userDao = Objects.requireNonNull(userDao, "userDao");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.loginThrottle = Objects.requireNonNull(loginThrottle, "loginThrottle");
    }

    public AuthenticatedUser authenticate(String username, char[] password) {
        Objects.requireNonNull(password, "password");
        try {
            if (username == null || username.isBlank() || password.length == 0) {
                throw invalidCredentials();
            }
            String normalizedUsername = username.trim();
            loginThrottle.beforeAttempt(normalizedUsername);

            try {
                Optional<UserAccount> found;
                try {
                    found = transactionManager.executeInTransaction(
                            (com.smartslot.db.TransactionCallback<Optional<UserAccount>>)
                                    connection -> userDao.findByUsername(connection, normalizedUsername));
                } catch (PersistenceException ex) {
                    logInfrastructureFailure("database-lookup", ex);
                    throw new AuthenticationException(
                            com.smartslot.db.DatabaseConnectionMessages.fromThrowable(ex), ex);
                }

                if (found.isEmpty()) {
                    passwordHasher.matchesDummy(password);
                    loginThrottle.recordFailure(normalizedUsername);
                    throw invalidCredentials();
                }

                UserAccount account = found.get();
                boolean passwordOk;
                try {
                    passwordOk = passwordHasher.matches(password, account.getPasswordHash());
                } catch (IllegalArgumentException ex) {
                    log.warn("Malformed stored password hash for user id={}", account.getId());
                    loginThrottle.recordFailure(normalizedUsername);
                    throw invalidCredentials();
                }

                if (!passwordOk
                        || account.getStatus() != UserStatus.ACTIVE
                        || account.getRole() != UserRole.ADMIN) {
                    loginThrottle.recordFailure(normalizedUsername);
                    throw invalidCredentials();
                }

                loginThrottle.recordSuccess(normalizedUsername);
                return new AuthenticatedUser(
                        account.getId(),
                        account.getUsername(),
                        account.getDisplayName(),
                        account.getRole(),
                        Instant.now());
            } catch (AuthenticationException ex) {
                throw ex;
            } catch (RuntimeException ex) {
                logInfrastructureFailure("unexpected", ex);
                throw new AuthenticationException(GENERIC_INFRASTRUCTURE_FAILURE, ex);
            }
        } finally {
            PasswordHasher.clear(password);
        }
    }

    public boolean hasAnyAdministrator() {
        return Boolean.TRUE.equals(transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<Boolean>) connection -> {
                    try (var ps = connection.prepareStatement(
                            "SELECT 1 FROM users WHERE role='ADMIN' AND status='ACTIVE' LIMIT 1");
                         var rs = ps.executeQuery()) {
                        return rs.next();
                    }
                }));
    }

    private static AuthenticationException invalidCredentials() {
        return new AuthenticationException(GENERIC_INVALID_CREDENTIALS);
    }

    private static void logInfrastructureFailure(String stage, Throwable cause) {
        JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(cause);
        String sqlState = report.sqlState() == null ? "n/a" : report.sqlState();
        String vendor = report.vendorErrorCode() == null ? "n/a" : String.valueOf(report.vendorErrorCode());
        log.warn(
                "Authentication infrastructure failure stage={} category={} exception={} sqlState={} vendorCode={} message={}",
                stage,
                report.category(),
                report.topExceptionClass(),
                sqlState,
                vendor,
                report.sanitizedMessage());
    }
}
