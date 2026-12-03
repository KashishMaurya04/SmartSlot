package com.smartslot.it.support;

import com.smartslot.db.AcceptedBaselines;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.it.IntegrationDbSupport;
import com.smartslot.tools.ManagedDatasetVerifier;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Capture/compare helpers for explicitly selected managed-dataset Failsafe runs.
 */
public final class ManagedDatasetSupport {

    private ManagedDatasetSupport() {
    }

    public static void requireExplicitManagedSelection() {
        if (!ManagedDatasetVerifier.isManagedModeSelected()) {
            throw new ConfigurationException(
                    "Managed dataset tests require -Dsmartslot.it.dataset=managed "
                            + "-Dsmartslot.it.dataset.confirm=I_CONFIRM_MANAGED_DATASET");
        }
    }

    public static Snapshot capture(PersistenceFactory factory) {
        Objects.requireNonNull(factory, "factory");
        Map<String, Integer> counts = IntegrationDbSupport.tableCounts(factory);
        if (counts.size() != 16) {
            throw new IllegalStateException("Expected 16 tables, found " + counts.size());
        }
        IntegrationDbSupport.assertLegitimateAdministratorPresent(factory);
        int leakedUsers = countItUsers(factory);
        if (leakedUsers > 0) {
            throw new IllegalStateException("Leaked it_* users present before managed capture: " + leakedUsers);
        }
        Map<String, String> fingerprints = IntegrationDbSupport.academicFingerprints(factory);
        String adminIdentity = adminIdentity(factory);
        return new Snapshot(counts, fingerprints, adminIdentity, IntegrationDbSupport.totalRecords(counts));
    }

    public static void assertUnchanged(Snapshot before, PersistenceFactory factory) {
        Snapshot after = capture(factory);
        if (!before.counts().equals(after.counts())) {
            throw new IllegalStateException(
                    "Managed dataset counts changed. before=" + before.counts() + " after=" + after.counts());
        }
        if (!before.fingerprints().equals(after.fingerprints())) {
            throw new IllegalStateException(
                    "Protected academic fingerprints changed while counts matched — "
                            + "update/delete-and-insert drift detected.");
        }
        if (!Objects.equals(before.adminIdentity(), after.adminIdentity())) {
            throw new IllegalStateException("Administrator identity changed during managed tests.");
        }
    }

    public static void assertNotSilentReferenceFallback(Map<String, Integer> observed) {
        try {
            AcceptedBaselines.resolve(observed);
            // Equal to a supported reference baseline — fine, but managed mode must still be explicit.
        } catch (IllegalStateException ignored) {
            // Non-reference counts are allowed only when managed mode was explicitly confirmed.
        }
        requireExplicitManagedSelection();
    }

    private static String adminIdentity(PersistenceFactory factory) {
        return factory.getTransactionManager().executeInTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT id, username, role, status FROM users");
                 ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("No administrator present.");
                }
                String identity = rs.getLong("id") + "|" + rs.getString("username")
                        + "|" + rs.getString("role") + "|" + rs.getString("status");
                if (rs.next()) {
                    throw new IllegalStateException("More than one users row present.");
                }
                return identity;
            }
        });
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

    public record Snapshot(
            Map<String, Integer> counts,
            Map<String, String> fingerprints,
            String adminIdentity,
            int total) {
        public Snapshot {
            counts = Map.copyOf(new LinkedHashMap<>(counts));
            fingerprints = Map.copyOf(new LinkedHashMap<>(fingerprints));
        }
    }
}
