package com.smartslot.it;

import com.smartslot.config.AppConfig;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.model.UserAccount;
import com.smartslot.model.enums.UserRole;
import com.smartslot.model.enums.UserStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityVerificationIT {

    private static PersistenceFactory factory;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(factory);
    }

    @Test
    void runtimeGrants_areDmlOnlyOnSmartslotDb() {
        List<String> grants = new ArrayList<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery("SHOW GRANTS")) {
                while (rs.next()) {
                    grants.add(rs.getString(1));
                }
            }
            return null;
        });

        String joined = String.join(" | ", grants).toUpperCase(Locale.ROOT);
        assertTrue(grants.stream().anyMatch(g -> g.toUpperCase(Locale.ROOT).contains("USAGE")),
                "Expected USAGE grant");
        assertTrue(joined.contains("SELECT") && joined.contains("INSERT")
                        && joined.contains("UPDATE") && joined.contains("DELETE"),
                "Expected DML privileges");
        assertTrue(joined.contains("SMARTSLOT_DB"), "Expected smartslot_db scope");
        assertFalse(joined.contains("ALL PRIVILEGES"));
        assertFalse(joined.contains("SUPER"));
        assertFalse(joined.contains("GRANT OPTION"));
        assertFalse(joined.contains("CREATE "));
        assertFalse(joined.contains("DROP "));
        assertFalse(joined.contains("ALTER "));
    }

    @Test
    void configAndModels_doNotExposeSecrets() {
        AppConfig config = IntegrationDbSupport.resolveLiveItConfig();
        assertFalse(config.toString().toLowerCase(Locale.ROOT).contains("password="));
        assertTrue(config.toString().contains("databasePasswordConfigured=true"));

        UserAccount user = new UserAccount();
        user.setUsername("sec_probe");
        user.setPasswordHash("hash-value-must-stay-hidden");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserStatus.ACTIVE);
        assertFalse(user.toString().contains("hash-value"));
        assertFalse(user.toString().toLowerCase(Locale.ROOT).contains("password"));
    }
}
