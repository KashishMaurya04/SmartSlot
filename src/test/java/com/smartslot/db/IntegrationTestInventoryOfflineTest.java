package com.smartslot.db;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ensures every Failsafe *IT class under com.smartslot.it uses the shared dataset guard.
 * Lives outside com.smartslot.it so Surefire does not exclude it.
 */
class IntegrationTestInventoryOfflineTest {

    private static final List<String> EXPECTED_IT_CLASSES = List.of(
            "AuthIntegrationIT",
            "BaselinePreservationIT",
            "ConstraintIntegrationIT",
            "DaoIntegrationIT",
            "DatabaseSafetyGuardIT",
            "Phase4AcademicCrudIT",
            "Phase5SchedulingIT",
            "Phase81ReportingIT",
            "Phase82ReportingCorrectnessIT",
            "SchedulingSnapshotIT",
            "SecurityVerificationIT",
            "TransactionManagerIT");

    @Test
    void allIntegrationTestClasses_useSharedDatasetModeMechanism() throws IOException {
        Path root = Path.of("src/test/java/com/smartslot/it");
        assertTrue(Files.isDirectory(root), "IT package missing");
        for (String simpleName : EXPECTED_IT_CLASSES) {
            Path file = root.resolve(simpleName + ".java");
            assertTrue(Files.isRegularFile(file), "Missing IT class source: " + simpleName);
            String source = Files.readString(file);
            boolean usesGuard = source.contains("assertSafeDatabase")
                    || source.contains("DatasetModeContext")
                    || source.contains("assertBaselineUnchanged");
            assertTrue(usesGuard, simpleName + " must use IntegrationDbSupport/DatasetModeContext guard");
        }
        try (Stream<Path> walk = Files.list(root)) {
            List<String> found = walk
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith("IT.java"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .sorted()
                    .toList();
            assertFalse(found.isEmpty());
            for (String name : found) {
                assertTrue(EXPECTED_IT_CLASSES.contains(name),
                        "Unexpected IT class not in inventory: " + name);
            }
            assertTrue(found.containsAll(EXPECTED_IT_CLASSES));
        }
    }
}
