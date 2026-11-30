package com.smartslot.db;

import com.smartslot.exception.TransactionException;
import com.smartslot.it.IntegrationDbSupport;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline regression: fixture rollback must run for ordinary exceptions and assertion failures,
 * and must occur before auto-commit is restored.
 */
class IntegrationRollbackHarnessTest {

    @Test
    void runInRollback_rollsBackBeforeRestoringAutoCommit_onAssertionError() {
        RecordingConnection recording = RecordingConnection.create();

        AssertionError thrown = assertThrows(AssertionError.class, () ->
                IntegrationDbSupport.runInRollback(() -> recording.proxy, connection -> {
                    throw new AssertionError("fixture assertion failed");
                }));

        assertEquals("fixture assertion failed", thrown.getMessage());
        assertTrue(recording.events.contains("rollback"));
        assertTrue(recording.events.indexOf("rollback") < recording.events.indexOf("setAutoCommit:true"),
                "rollback must precede auto-commit restore to avoid accidental commit");
        assertTrue(recording.events.contains("close"));
    }

    @Test
    void runInRollback_rollsBackOnOrdinaryRuntimeException() {
        RecordingConnection recording = RecordingConnection.create();

        assertThrows(IllegalStateException.class, () ->
                IntegrationDbSupport.runInRollback(() -> recording.proxy, connection -> {
                    throw new IllegalStateException("boom");
                }));

        assertTrue(recording.events.indexOf("rollback") < recording.events.indexOf("setAutoCommit:true"));
    }

    @Test
    void runInRollback_rollsBackAfterSuccessfulCallback() {
        RecordingConnection recording = RecordingConnection.create();

        IntegrationDbSupport.runInRollback(() -> recording.proxy, connection -> {
            // successful fixture work
        });

        assertEquals(List.of("setAutoCommit:false", "rollback", "setAutoCommit:true", "close"), recording.events);
    }

    @Test
    void runInRollback_discardsConnectionWithoutRestoringAutoCommit_whenRollbackFails() {
        RecordingConnection recording = RecordingConnection.createFailingRollback();

        TransactionException thrown = assertThrows(TransactionException.class, () ->
                IntegrationDbSupport.runInRollback(() -> recording.proxy, connection -> {
                    // success path still must roll back fixtures
                }));

        assertTrue(thrown.getMessage().contains("Rollback failed"));
        assertTrue(recording.events.contains("rollback"));
        assertTrue(recording.events.contains("close"));
        assertTrue(recording.events.stream().noneMatch(e -> e.equals("setAutoCommit:true")),
                "auto-commit must not be restored after rollback failure");
    }

    private static final class RecordingConnection {
        private final List<String> events = new ArrayList<>();
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private final AtomicBoolean autoCommit = new AtomicBoolean(true);
        private final boolean failRollback;
        private final Connection proxy;

        private RecordingConnection(Connection proxy, boolean failRollback) {
            this.proxy = proxy;
            this.failRollback = failRollback;
        }

        static RecordingConnection create() {
            return create(false);
        }

        static RecordingConnection createFailingRollback() {
            return create(true);
        }

        private static RecordingConnection create(boolean failRollback) {
            AtomicReference<RecordingConnection> holder = new AtomicReference<>();
            Connection proxy = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (p, method, args) -> {
                        RecordingConnection self = holder.get();
                        return switch (method.getName()) {
                            case "getAutoCommit" -> self.autoCommit.get();
                            case "setAutoCommit" -> {
                                self.autoCommit.set((Boolean) args[0]);
                                self.events.add("setAutoCommit:" + args[0]);
                                yield null;
                            }
                            case "commit" -> {
                                self.events.add("commit");
                                yield null;
                            }
                            case "rollback" -> {
                                self.events.add("rollback");
                                if (self.failRollback) {
                                    throw new java.sql.SQLException("simulated rollback failure", "40001");
                                }
                                yield null;
                            }
                            case "close" -> {
                                self.events.add("close");
                                self.closed.set(true);
                                yield null;
                            }
                            case "isClosed" -> self.closed.get();
                            case "toString" -> "RecordingConnection";
                            case "hashCode" -> System.identityHashCode(p);
                            case "equals" -> p == args[0];
                            default -> throw new UnsupportedOperationException(method.getName());
                        };
                    });
            RecordingConnection recording = new RecordingConnection(proxy, failRollback);
            holder.set(recording);
            return recording;
        }
    }
}
