package com.smartslot.db;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionManagerTest {

    @Test
    void executeInTransaction_commitsOnSuccessAndCloses() {
        RecordingConnection recording = RecordingConnection.create();
        TransactionManager manager = new TransactionManager(() -> recording.proxy);

        String result = manager.executeInTransaction(connection -> "ok");

        assertEquals("ok", result);
        assertEquals(List.of("setAutoCommit:false", "commit", "setAutoCommit:true", "close"), recording.events);
        assertTrue(recording.closed.get());
    }

    @Test
    void executeInTransaction_rollsBackOnRuntimeFailure() {
        RecordingConnection recording = RecordingConnection.create();
        TransactionManager manager = new TransactionManager(() -> recording.proxy);

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () ->
                manager.executeInTransaction((TransactionCallback<Void>) connection -> {
                    throw new IllegalStateException("boom");
                }));

        assertEquals("boom", thrown.getMessage());
        assertTrue(recording.events.contains("rollback"));
        assertTrue(recording.events.indexOf("rollback") < recording.events.indexOf("setAutoCommit:true"));
        assertTrue(recording.events.contains("close"));
    }

    @Test
    void executeInTransaction_rollsBackOnAssertionErrorBeforeRestoringAutoCommit() {
        RecordingConnection recording = RecordingConnection.create();
        TransactionManager manager = new TransactionManager(() -> recording.proxy);

        AssertionError thrown = assertThrows(AssertionError.class, () ->
                manager.executeInTransaction((TransactionCallback<Void>) connection -> {
                    throw new AssertionError("assert-boom");
                }));

        assertEquals("assert-boom", thrown.getMessage());
        assertTrue(recording.events.contains("rollback"));
        assertTrue(recording.events.indexOf("rollback") < recording.events.indexOf("setAutoCommit:true"));
    }

    @Test
    void executeInTransaction_translatesSqlExceptionAndRollsBack() {
        RecordingConnection recording = RecordingConnection.create();
        TransactionManager manager = new TransactionManager(() -> recording.proxy);

        com.smartslot.exception.DataIntegrityException thrown = assertThrows(
                com.smartslot.exception.DataIntegrityException.class, () ->
                manager.executeInTransaction((TransactionCallback<Void>) connection -> {
                    throw new SQLException("constraint", "23000");
                }));

        assertEquals("23000", thrown.getSqlState());
        assertTrue(recording.events.contains("rollback"));
    }

    @Test
    void connectionProviderFailure_propagatesWithoutCallback() {
        AtomicInteger calls = new AtomicInteger();
        TransactionManager manager = new TransactionManager(() -> {
            throw new com.smartslot.exception.DatabaseConnectionException("down", null);
        });

        assertThrows(com.smartslot.exception.DatabaseConnectionException.class, () ->
                manager.executeInTransaction((TransactionCallback<Void>) connection -> {
                    calls.incrementAndGet();
                    return null;
                }));
        assertEquals(0, calls.get());
    }

    @Test
    void executeInTransaction_discardsConnectionWithoutRestoringAutoCommit_whenRollbackFails() {
        RecordingConnection recording = RecordingConnection.createFailingRollback();
        TransactionManager manager = new TransactionManager(() -> recording.proxy);

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () ->
                manager.executeInTransaction((TransactionCallback<Void>) connection -> {
                    throw new IllegalStateException("primary-boom");
                }));

        assertEquals("primary-boom", thrown.getMessage());
        assertEquals(1, thrown.getSuppressed().length);
        assertTrue(thrown.getSuppressed()[0].getMessage().contains("Rollback failed"));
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
                                    throw new SQLException("simulated rollback failure", "40001");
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
