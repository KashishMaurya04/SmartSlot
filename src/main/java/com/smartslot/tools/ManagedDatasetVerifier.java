package com.smartslot.tools;

import com.smartslot.config.AppConfig;
import com.smartslot.db.AcceptedBaselines;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.ConfigurationException;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Explicit managed-dataset verification for operator-selected non-reference databases.
 * <p>
 * Default Phase 4 acceptance uses reference mode ({@code phase3-admin} / 688). Managed mode
 * never activates merely because counts differ — both system properties must be set:
 * <ul>
 *   <li>{@code -Dsmartslot.it.dataset=managed}</li>
 *   <li>{@code -Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET}</li>
 * </ul>
 * This class lives under {@code tools} for the operator probe; fingerprint helpers used by
 * tests are duplicated in test support to avoid main→test dependency. Prefer
 * {@code com.smartslot.it.support.ManagedDatasetSupport} from Failsafe tests.
 */
public final class ManagedDatasetVerifier {

    public static final String MODE_PROPERTY = "smartslot.it.dataset";
    public static final String CONFIRM_PROPERTY = "smartslot.it.dataset.confirm";
    public static final String CONFIRM_VALUE = "I_CONFIRM_MANAGED_DATASET";
    public static final String MODE_REFERENCE = "reference";
    public static final String MODE_MANAGED = "managed";

    private ManagedDatasetVerifier() {
    }

    public static void main(String[] args) {
        String mode = System.getProperty(MODE_PROPERTY, MODE_REFERENCE);
        System.out.println("ManagedDatasetVerifier mode=" + mode);
        try {
            if (MODE_REFERENCE.equalsIgnoreCase(mode)) {
                int code = runReference();
                System.exit(code);
            }
            if (MODE_MANAGED.equalsIgnoreCase(mode)) {
                requireManagedConfirmation();
                int code = runManagedProbe();
                System.exit(code);
            }
            throw new ConfigurationException(
                    "Unknown " + MODE_PROPERTY + "=" + mode + " (supported: reference, managed)");
        } catch (ConfigurationException ex) {
            System.err.println("CONFIG_ERROR: " + ex.getMessage());
            System.exit(2);
        } catch (Exception ex) {
            System.err.println("FAIL: " + ex.getMessage());
            System.exit(3);
        }
    }

    public static void requireManagedConfirmation() {
        if (!MODE_MANAGED.equalsIgnoreCase(System.getProperty(MODE_PROPERTY))) {
            throw new ConfigurationException("Managed dataset mode was not selected.");
        }
        if (!CONFIRM_VALUE.equals(System.getProperty(CONFIRM_PROPERTY))) {
            throw new ConfigurationException(
                    "Managed dataset mode requires -D" + CONFIRM_PROPERTY + "=" + CONFIRM_VALUE);
        }
    }

    public static boolean isManagedModeSelected() {
        return MODE_MANAGED.equalsIgnoreCase(System.getProperty(MODE_PROPERTY))
                && CONFIRM_VALUE.equals(System.getProperty(CONFIRM_PROPERTY));
    }

    private static int runReference() {
        AppConfig config = AppConfig.fromEnvironment();
        if (!config.isDatabaseConfigComplete()) {
            System.err.println("PENDING: SMARTSLOT_DB_* not configured.");
            return 2;
        }
        PersistenceFactory factory = new PersistenceFactory(config);
        // Delegate to IntegrationDbSupport is not available from main — inline health + count check
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        if (!health.isHealthy()) {
            System.err.println("FAIL: health check failed");
            return 3;
        }
        Map<String, Integer> counts = tableCounts(factory);
        if (!Objects.equals(counts, AcceptedBaselines.PHASE3_POST_BOOTSTRAP)) {
            System.err.println("FAIL: reference baseline mismatch. Observed=" + counts);
            System.err.println("HINT: use managed mode only with explicit confirmation properties.");
            return 4;
        }
        System.out.println("REFERENCE_OK total=" + AcceptedBaselines.PHASE3_TOTAL);
        return 0;
    }

    private static int runManagedProbe() {
        AppConfig config = AppConfig.fromEnvironment();
        if (!config.isDatabaseConfigComplete()) {
            System.err.println("PENDING: SMARTSLOT_DB_* not configured.");
            return 2;
        }
        PersistenceFactory factory = new PersistenceFactory(config);
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        System.out.println("health.database=" + health.databaseName());
        System.out.println("health.account=" + health.authenticatedAccount());
        if (!health.isHealthy()) {
            System.err.println("FAIL: health check failed");
            return 3;
        }
        Map<String, Integer> counts = tableCounts(factory);
        if (counts.size() != 16) {
            System.err.println("FAIL: expected 16 tables, found " + counts.size());
            return 4;
        }
        int itUsers = countItUsers(factory);
        if (itUsers > 0) {
            System.err.println("FAIL: leaked it_* users detected count=" + itUsers);
            return 4;
        }
        System.out.println("MANAGED_PROBE_OK tables=16 total=" + counts.values().stream().mapToInt(Integer::intValue).sum());
        System.out.println("NOTE: Failsafe managed capture/compare runs only under -Pdb-it with both properties set.");
        return 0;
    }

    private static Map<String, Integer> tableCounts(PersistenceFactory factory) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            for (String table : AcceptedBaselines.TABLE_ORDER) {
                try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    counts.put(table, rs.getInt(1));
                }
            }
            return null;
        });
        return counts;
    }

    private static int countItUsers(PersistenceFactory factory) {
        return factory.getTransactionManager().executeInTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT COUNT(*) FROM users WHERE LOWER(username) LIKE 'it\\_%' ESCAPE '\\\\'");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        });
    }
}
