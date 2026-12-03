package com.smartslot.db;

import com.smartslot.exception.ValidationException;
import com.smartslot.it.support.SharedRollbackConnectionProvider;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Savepoint;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedRollbackConnectionProviderTest {

    @Test
    void proxyNeverPhysicallyCommitsOrEnablesAutoCommit() throws Exception {
        RecordingConnection real = RecordingConnection.create();
        SharedRollbackConnectionProvider provider = new SharedRollbackConnectionProvider(dataSource(real.proxy));

        Connection proxy = provider.getConnection();
        assertSame(proxy, provider.getConnection());
        assertTrue(real.events.contains("setAutoCommit:false"));

        proxy.setAutoCommit(false);
        proxy.commit();
        proxy.setAutoCommit(false); // TM restore after commit
        proxy.close();
        proxy.setAutoCommit(true);

        assertFalse(real.events.contains("commit"), "logical commit must not physically commit");
        assertTrue(real.events.stream().noneMatch(e -> e.equals("setAutoCommit:true")),
                "proxy must not restore auto-commit mid-test");
        assertTrue(real.events.stream().anyMatch(e -> e.startsWith("setSavepoint:")));
        assertTrue(real.events.contains("releaseSavepoint"));

        provider.rollbackAll();
        assertTrue(real.events.contains("rollback"));
        assertTrue(real.events.contains("RELEASE_ALL_LOCKS"));

        provider.close();
        assertTrue(real.events.contains("close"));
    }

    @Test
    void successfulFixtureRemainsVisibleAcrossSubsequentUnits() {
        RecordingConnection real = RecordingConnection.create();
        SharedRollbackConnectionProvider provider = new SharedRollbackConnectionProvider(dataSource(real.proxy));
        TransactionManager tm = new TransactionManager(provider);
        List<String> work = new ArrayList<>();

        tm.executeInTransaction((TransactionCallback<Long>) c -> {
            work.add("A");
            c.prepareStatement("INSERT A");
            return 1L;
        });
        tm.executeInTransaction((TransactionCallback<Long>) c -> {
            work.add("B");
            c.prepareStatement("INSERT B");
            return 2L;
        });

        assertEquals(List.of("A", "B"), work);
        assertEquals(0, real.fullRollbackCount.get(), "successful units must not full-rollback");
        assertEquals(0, real.savepointRollbackCount.get());
        assertTrue(real.releaseCount.get() >= 2);

        provider.rollbackAll();
        assertEquals(1, real.fullRollbackCount.get());
        provider.close();
    }

    @Test
    void expectedValidationFailureDoesNotEraseEarlierFixtures() {
        RecordingConnection real = RecordingConnection.create();
        SharedRollbackConnectionProvider provider = new SharedRollbackConnectionProvider(dataSource(real.proxy));
        TransactionManager tm = new TransactionManager(provider);

        tm.executeInTransaction((TransactionCallback<Long>) c -> {
            c.prepareStatement("INSERT fixture A");
            return 1L;
        });
        assertThrows(ValidationException.class, () -> tm.executeInTransaction((TransactionCallback<Void>) c -> {
            c.prepareStatement("INSERT fixture B");
            throw new ValidationException("expected validation failure");
        }));
        tm.executeInTransaction((TransactionCallback<Void>) c -> {
            c.prepareStatement("SELECT fixture A still visible");
            return null;
        });

        assertEquals(0, real.fullRollbackCount.get());
        assertTrue(real.savepointRollbackCount.get() >= 1,
                "failed unit must roll back to its savepoint");
        assertTrue(real.statements.stream().anyMatch(s -> s.contains("fixture A")));
        assertTrue(real.statements.stream().anyMatch(s -> s.contains("still visible")));

        provider.rollbackAll();
        assertEquals(1, real.fullRollbackCount.get());
        provider.close();
    }

    @Test
    void failedUnitWithPriorDmlRollsBackOnlyItsSavepoint() {
        RecordingConnection real = RecordingConnection.create();
        SharedRollbackConnectionProvider provider = new SharedRollbackConnectionProvider(dataSource(real.proxy));
        TransactionManager tm = new TransactionManager(provider);

        tm.executeInTransaction((TransactionCallback<Long>) c -> {
            c.prepareStatement("INSERT keep-me");
            return 1L;
        });

        assertThrows(IllegalStateException.class, () -> tm.executeInTransaction((TransactionCallback<Void>) c -> {
            c.prepareStatement("INSERT undo-me");
            throw new IllegalStateException("boom after DML");
        }));

        assertEquals(0, real.fullRollbackCount.get());
        assertTrue(real.savepointRollbackCount.get() >= 1);
        assertNotNull(real.lastRolledSavepoint.get(), "rollback must target the failed unit savepoint");

        provider.rollbackAll();
        provider.close();
    }

    @Test
    void unexpectedErrorStillUsesSavepointRollbackAndFinalCleanupDiscardsAll() {
        RecordingConnection real = RecordingConnection.create();
        SharedRollbackConnectionProvider provider = new SharedRollbackConnectionProvider(dataSource(real.proxy));
        TransactionManager tm = new TransactionManager(provider);

        tm.executeInTransaction((TransactionCallback<Long>) c -> {
            c.prepareStatement("INSERT kept-until-cleanup");
            return 1L;
        });
        AssertionError thrown = assertThrows(AssertionError.class, () ->
                tm.executeInTransaction((TransactionCallback<Void>) c -> {
                    c.prepareStatement("INSERT failed-unit");
                    throw new AssertionError("unexpected");
                }));
        assertEquals("unexpected", thrown.getMessage());
        assertEquals(0, real.fullRollbackCount.get());
        assertTrue(real.savepointRollbackCount.get() >= 1);

        provider.close();
        assertTrue(real.fullRollbackCount.get() >= 1, "close must physically roll back all fixtures");
        assertFalse(real.events.contains("commit"));
    }

    private static DataSource dataSource(Connection connection) {
        return new DataSource() {
            @Override
            public Connection getConnection() {
                return connection;
            }

            @Override
            public Connection getConnection(String username, String password) {
                return connection;
            }

            @Override
            public java.io.PrintWriter getLogWriter() {
                return null;
            }

            @Override
            public void setLogWriter(java.io.PrintWriter out) {
            }

            @Override
            public void setLoginTimeout(int seconds) {
            }

            @Override
            public int getLoginTimeout() {
                return 0;
            }

            @Override
            public java.util.logging.Logger getParentLogger() {
                return java.util.logging.Logger.getGlobal();
            }

            @Override
            public <T> T unwrap(Class<T> iface) {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean isWrapperFor(Class<?> iface) {
                return false;
            }
        };
    }

    private static final class TestSavepoint implements Savepoint {
        private final int id;
        private final String name;

        private TestSavepoint(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public int getSavepointId() {
            return id;
        }

        @Override
        public String getSavepointName() {
            return name;
        }
    }

    private static final class RecordingConnection {
        private final List<String> events = new ArrayList<>();
        private final List<String> statements = new ArrayList<>();
        private final AtomicInteger fullRollbackCount = new AtomicInteger();
        private final AtomicInteger savepointRollbackCount = new AtomicInteger();
        private final AtomicInteger releaseCount = new AtomicInteger();
        private final AtomicInteger savepointSeq = new AtomicInteger();
        private final AtomicReference<Savepoint> lastRolledSavepoint = new AtomicReference<>();
        private final AtomicBoolean closed = new AtomicBoolean();
        private final Connection proxy;

        private RecordingConnection(Connection proxy) {
            this.proxy = proxy;
        }

        static RecordingConnection create() {
            AtomicReference<RecordingConnection> self = new AtomicReference<>();
            Connection proxy = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (p, method, args) -> self.get().invoke(method.getName(), args, p));
            RecordingConnection recording = new RecordingConnection(proxy);
            self.set(recording);
            return recording;
        }

        private Object invoke(String name, Object[] args, Object proxyIdentity) {
            return switch (name) {
                case "commit" -> {
                    events.add("commit");
                    yield null;
                }
                case "close" -> {
                    events.add("close");
                    closed.set(true);
                    yield null;
                }
                case "setAutoCommit" -> {
                    events.add("setAutoCommit:" + args[0]);
                    yield null;
                }
                case "getAutoCommit" -> Boolean.FALSE;
                case "isClosed" -> closed.get();
                case "rollback" -> {
                    if (args != null && args.length == 1 && args[0] instanceof Savepoint sp) {
                        events.add("rollback:savepoint");
                        savepointRollbackCount.incrementAndGet();
                        lastRolledSavepoint.set(sp);
                    } else {
                        events.add("rollback");
                        fullRollbackCount.incrementAndGet();
                    }
                    yield null;
                }
                case "setSavepoint" -> {
                    String label = args != null && args.length > 0 ? String.valueOf(args[0]) : "";
                    events.add("setSavepoint:" + label);
                    yield new TestSavepoint(savepointSeq.incrementAndGet(), label);
                }
                case "releaseSavepoint" -> {
                    events.add("releaseSavepoint");
                    releaseCount.incrementAndGet();
                    yield null;
                }
                case "prepareStatement" -> {
                    String sql = String.valueOf(args[0]);
                    statements.add(sql);
                    if (sql.contains("RELEASE_ALL_LOCKS")) {
                        events.add("RELEASE_ALL_LOCKS");
                    }
                    yield preparedStatementStub();
                }
                case "hashCode" -> System.identityHashCode(proxyIdentity);
                case "equals" -> proxyIdentity == args[0];
                case "toString" -> "RecordingConnection";
                default -> throw new UnsupportedOperationException(name);
            };
        }
    }

    private static PreparedStatement preparedStatementStub() {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("executeQuery".equals(name)) {
                        return resultSetStub();
                    }
                    if ("close".equals(name) || name.startsWith("set") || "clearParameters".equals(name)
                            || "addBatch".equals(name)) {
                        return null;
                    }
                    if ("executeUpdate".equals(name) || "execute".equals(name)) {
                        return 0;
                    }
                    if ("getUpdateCount".equals(name)) {
                        return 0;
                    }
                    if ("getMoreResults".equals(name) || "getGeneratedKeys".equals(name)) {
                        return resultSetStub();
                    }
                    if ("hashCode".equals(name)) {
                        return System.identityHashCode(proxy);
                    }
                    if ("equals".equals(name)) {
                        return proxy == args[0];
                    }
                    if ("toString".equals(name)) {
                        return "PreparedStatementStub";
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static ResultSet resultSetStub() {
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("next".equals(name)) {
                        return false;
                    }
                    if ("close".equals(name)) {
                        return null;
                    }
                    if ("hashCode".equals(name)) {
                        return System.identityHashCode(proxy);
                    }
                    if ("equals".equals(name)) {
                        return proxy == args[0];
                    }
                    if ("toString".equals(name)) {
                        return "ResultSetStub";
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        throw new UnsupportedOperationException(type.getName());
    }
}
