package com.smartslot.it.support;

import com.smartslot.db.AcceptedBaselines;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.it.IntegrationDbSupport;
import com.smartslot.tools.ManagedDatasetVerifier;

import java.util.Map;
import java.util.Objects;

/**
 * JVM-wide dataset mode for Failsafe integration tests.
 * <ul>
 *   <li>Strict reference: exact {@link AcceptedBaselines#PHASE3_POST_BOOTSTRAP} (688).</li>
 *   <li>Managed: requires both authorization properties; captures an immutable pre-test baseline
 *       (counts + fingerprints). Does not hard-code 818.</li>
 * </ul>
 * Managed mode never activates from counts alone. Invalid/incomplete managed authorization
 * fails closed and does not fall back to reference mode.
 */
public final class DatasetModeContext {

    public enum Mode {
        REFERENCE_PHASE3,
        MANAGED
    }

    private static final Object LOCK = new Object();
    private static volatile Session session;

    private DatasetModeContext() {
    }

    /**
     * Identity + mode selection. Captures managed baseline exactly once; later calls re-check
     * preservation against that immutable snapshot (cannot silently recapture to hide drift).
     */
    public static Session ensureInitialized(PersistenceFactory factory) {
        Objects.requireNonNull(factory, "factory");
        synchronized (LOCK) {
            if (session != null) {
                assertPreservedAgainstSession(factory, session);
                return session;
            }
            IntegrationDbSupport.assertHealthyDatabaseIdentity(factory);
            Map<String, Integer> counts = IntegrationDbSupport.tableCounts(factory);
            if (counts.size() != 16) {
                throw new IllegalStateException("Expected 16 tables, found " + counts.size());
            }

            if (Objects.equals(counts, AcceptedBaselines.PHASE3_POST_BOOTSTRAP)) {
                if (ManagedDatasetVerifier.isManagedModeSelected()) {
                    // Explicit managed against a DB that happens to equal reference — allowed,
                    // but still capture a managed snapshot for preservation semantics.
                    ManagedDatasetSupport.requireExplicitManagedSelection();
                    ManagedDatasetSupport.Snapshot snap = ManagedDatasetSupport.capture(factory);
                    session = Session.managed(snap);
                    return session;
                }
                session = Session.reference(Map.copyOf(counts));
                return session;
            }

            if (!ManagedDatasetVerifier.isManagedModeSelected()) {
                throw new IllegalStateException(
                        "Unsupported database baseline. Accepted totals are "
                                + AcceptedBaselines.PHASE2_TOTAL
                                + " (users=0) or "
                                + AcceptedBaselines.PHASE3_TOTAL
                                + " (users=1 ACTIVE ADMIN). Observed total="
                                + IntegrationDbSupport.totalRecords(counts)
                                + ". For a non-reference demonstration dataset re-run with "
                                + "-D" + ManagedDatasetVerifier.MODE_PROPERTY + "="
                                + ManagedDatasetVerifier.MODE_MANAGED
                                + " -D" + ManagedDatasetVerifier.CONFIRM_PROPERTY + "="
                                + ManagedDatasetVerifier.CONFIRM_VALUE);
            }
            ManagedDatasetSupport.requireExplicitManagedSelection();
            ManagedDatasetSupport.Snapshot snap = ManagedDatasetSupport.capture(factory);
            session = Session.managed(snap);
            return session;
        }
    }

    public static Session requireSession() {
        Session current = session;
        if (current == null) {
            throw new IllegalStateException(
                    "DatasetModeContext was not initialized. Call ensureInitialized / assertSafeDatabase first.");
        }
        return current;
    }

    public static Mode currentMode() {
        return requireSession().mode();
    }

    public static boolean isManaged() {
        return currentMode() == Mode.MANAGED;
    }

    public static boolean isReference() {
        return currentMode() == Mode.REFERENCE_PHASE3;
    }

    /** Expected table counts for the active mode (reference map or captured managed baseline). */
    public static Map<String, Integer> expectedCounts() {
        return requireSession().expectedCounts();
    }

    public static int expectedTotal() {
        return requireSession().expectedTotal();
    }

    public static void assertUnchanged(PersistenceFactory factory) {
        ensureInitialized(factory);
        assertPreservedAgainstSession(factory, requireSession());
    }

    /** Test-only reset — never call from production IT paths except offline unit tests. */
    public static void resetForOfflineTests() {
        synchronized (LOCK) {
            session = null;
        }
    }

    private static void assertPreservedAgainstSession(PersistenceFactory factory, Session active) {
        IntegrationDbSupport.assertHealthyDatabaseIdentity(factory);
        if (active.mode() == Mode.REFERENCE_PHASE3) {
            Map<String, Integer> counts = IntegrationDbSupport.tableCounts(factory);
            if (!Objects.equals(AcceptedBaselines.PHASE3_POST_BOOTSTRAP, counts)) {
                throw new IllegalStateException(
                        "Reference baseline drifted. expected="
                                + AcceptedBaselines.PHASE3_POST_BOOTSTRAP
                                + " actual=" + counts);
            }
            return;
        }
        ManagedDatasetSupport.assertUnchanged(active.managedSnapshot(), factory);
    }

    public record Session(
            Mode mode,
            Map<String, Integer> expectedCounts,
            int expectedTotal,
            ManagedDatasetSupport.Snapshot managedSnapshot) {

        public Session {
            expectedCounts = Map.copyOf(expectedCounts);
        }

        static Session reference(Map<String, Integer> counts) {
            return new Session(
                    Mode.REFERENCE_PHASE3,
                    counts,
                    IntegrationDbSupport.totalRecords(counts),
                    null);
        }

        static Session managed(ManagedDatasetSupport.Snapshot snapshot) {
            return new Session(
                    Mode.MANAGED,
                    snapshot.counts(),
                    snapshot.total(),
                    snapshot);
        }
    }
}
