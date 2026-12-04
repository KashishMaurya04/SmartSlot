package com.smartslot.ui.auth;

import com.smartslot.config.DatabaseConnectionSettings;
import com.smartslot.config.InMemoryCredentialStore;
import com.smartslot.config.LocalDatabaseConfigRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class DatabaseSetupDialogEdtTest {

    @TempDir
    Path tempDir;

    @Test
    void constructDialogOnEdt_doesNotBlockOrPersistPasswordInSettingsFile() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        LocalDatabaseConfigRepository repo =
                new LocalDatabaseConfigRepository(tempDir, new InMemoryCredentialStore());
        AtomicReference<DatabaseSetupDialog> dialogRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            DatabaseSetupDialog dialog = new DatabaseSetupDialog(null, repo);
            dialogRef.set(dialog);
            dialog.dispose();
        });

        assertNotNull(dialogRef.get());
        assertFalse(repo.load().isPresent());
        // Defaults remain available for the form without writing secrets.
        assertNotNull(DatabaseConnectionSettings.defaults().toJdbcUrl());
    }
}
