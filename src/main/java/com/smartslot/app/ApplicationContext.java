package com.smartslot.app;

import com.smartslot.config.AppConfig;
import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcDashboardRepository;
import com.smartslot.dao.jdbc.JdbcUserDao;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.security.LoginThrottle;
import com.smartslot.security.PasswordHasher;
import com.smartslot.service.AdminBootstrapService;
import com.smartslot.service.AuthenticationService;
import com.smartslot.service.DashboardService;
import com.smartslot.session.SessionManager;

/**
 * Composition root for Phase 3 desktop application dependencies.
 */
public final class ApplicationContext {

    private final AppConfig config;
    private final PersistenceFactory persistenceFactory;
    private final PasswordHasher passwordHasher;
    private final SessionManager sessionManager;
    private final AuthenticationService authenticationService;
    private final DashboardService dashboardService;
    private final AdminBootstrapService adminBootstrapService;

    public ApplicationContext(AppConfig config) {
        this.config = config;
        if (config.isDatabaseConfigComplete()) {
            this.persistenceFactory = new PersistenceFactory(config);
        } else {
            this.persistenceFactory = null;
        }
        this.passwordHasher = new PasswordHasher();
        this.sessionManager = new SessionManager();
        LoginThrottle throttle = new LoginThrottle();
        if (persistenceFactory != null) {
            this.authenticationService = new AuthenticationService(
                    persistenceFactory.getTransactionManager(),
                    persistenceFactory.userDao(),
                    passwordHasher,
                    throttle);
            this.dashboardService = new DashboardService(
                    persistenceFactory.getTransactionManager(),
                    persistenceFactory.getHealthCheck(),
                    new JdbcAcademicTermDao(),
                    new JdbcDashboardRepository());
            this.adminBootstrapService = new AdminBootstrapService(
                    persistenceFactory.getTransactionManager(),
                    persistenceFactory.getHealthCheck(),
                    new JdbcUserDao(),
                    passwordHasher);
        } else {
            this.authenticationService = null;
            this.dashboardService = null;
            this.adminBootstrapService = null;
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
}
