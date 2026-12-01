package com.smartslot.service;

import com.smartslot.dao.UserDao;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.TransactionManager;
import com.smartslot.model.UserAccount;
import com.smartslot.security.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminBootstrapServiceTest {

  private PasswordHasher hasher;
  private DatabaseHealthCheck healthCheck;
  private AdminBootstrapService service;

  @BeforeEach
  void setUp() {
    hasher = new PasswordHasher(PasswordHasher.MIN_ITERATIONS);
    healthCheck = new DatabaseHealthCheck(BootstrapProxies::healthConnection);
    service =
        new AdminBootstrapService(
            new TransactionManager(() -> BootstrapProxies.bootstrapConnection(0)),
            healthCheck,
            noopUserDao(),
            hasher);
  }

  @Test
  void bootstrap_rejectsPasswordMismatch() {
    char[] password = "valid-pass-15chars".toCharArray();
    char[] confirm = "valid-pass-15charX".toCharArray();
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                service.bootstrapFirstAdministrator(
                    "admin", "Administrator", password.clone(), confirm.clone(), true));
    assertTrue(ex.getMessage().contains("confirmation"));
  }

  @Test
  void bootstrap_requiresOperatorConfirmation() {
    char[] password = "valid-pass-15chars".toCharArray();
    assertThrows(
        IllegalStateException.class,
        () ->
            service.bootstrapFirstAdministrator(
                "admin", "Administrator", password.clone(), password.clone(), false));
  }

  @Test
  void bootstrap_refusesWhenUsersAlreadyExist() {
    char[] password = "valid-pass-15chars".toCharArray();
    AdminBootstrapService guarded =
        new AdminBootstrapService(
            new TransactionManager(() -> BootstrapProxies.bootstrapConnection(3)),
            healthCheck,
            noopUserDao(),
            hasher);

    IllegalStateException ex =
        assertThrows(
            IllegalStateException.class,
            () ->
                guarded.bootstrapFirstAdministrator(
                    "admin", "Administrator", password.clone(), password.clone(), true));
    assertTrue(ex.getMessage().contains("already has"));
    assertTrue(ex.getMessage().contains("3"));
  }

  private static UserDao noopUserDao() {
    return new UserDao() {
      @Override
      public Optional<UserAccount> findById(Connection c, long id) {
        throw new UnsupportedOperationException();
      }

      @Override
      public Optional<UserAccount> findByUsername(Connection c, String username) {
        throw new UnsupportedOperationException();
      }

      @Override
      public long insert(Connection c, UserAccount user) {
        throw new UnsupportedOperationException();
      }

      @Override
      public int update(Connection c, UserAccount user) {
        throw new UnsupportedOperationException();
      }
    };
  }

  static final class BootstrapProxies {

    private BootstrapProxies() {}

    static Connection healthConnection() {
      return (Connection)
          Proxy.newProxyInstance(
              Connection.class.getClassLoader(),
              new Class<?>[] {Connection.class},
              (proxy, method, args) -> {
                if ("prepareStatement".equals(method.getName())) {
                  return healthStatement();
                }
                return connectionDefaults(proxy, method, args);
              });
    }

    static Connection bootstrapConnection(int userCount) {
      return (Connection)
          Proxy.newProxyInstance(
              Connection.class.getClassLoader(),
              new Class<?>[] {Connection.class},
              (proxy, method, args) -> {
                if ("prepareStatement".equals(method.getName())) {
                  return bootstrapStatement(String.valueOf(args[0]), userCount);
                }
                return connectionDefaults(proxy, method, args);
              });
    }

    private static Object connectionDefaults(Object proxy, java.lang.reflect.Method method, Object[] args) {
      return switch (method.getName()) {
        case "getAutoCommit" -> true;
        case "setAutoCommit", "commit", "rollback", "close" -> null;
        case "isClosed" -> false;
        case "hashCode" -> System.identityHashCode(proxy);
        case "equals" -> proxy == args[0];
        case "toString" -> "BootstrapConnection";
        default -> null;
      };
    }

    private static PreparedStatement healthStatement() {
      return (PreparedStatement)
          Proxy.newProxyInstance(
              PreparedStatement.class.getClassLoader(),
              new Class<?>[] {PreparedStatement.class},
              (proxy, method, args) -> {
                if ("executeQuery".equals(method.getName())) {
                  return healthResultSet();
                }
                if ("close".equals(method.getName())) {
                  return null;
                }
                return null;
              });
    }

    private static ResultSet healthResultSet() {
      return (ResultSet)
          Proxy.newProxyInstance(
              ResultSet.class.getClassLoader(),
              new Class<?>[] {ResultSet.class},
              (proxy, method, args) ->
                  switch (method.getName()) {
                    case "next" -> true;
                    case "getInt" -> 1;
                    case "getString" ->
                        switch (String.valueOf(args[0])) {
                          case "db_name" -> "smartslot_db";
                          case "authenticated_account" -> "smartslot_app@localhost";
                          case "server_version" -> "26.10.0";
                          default -> "";
                        };
                    case "close" -> null;
                    default -> null;
                  });
    }

    private static PreparedStatement bootstrapStatement(String sql, int userCount) {
      return (PreparedStatement)
          Proxy.newProxyInstance(
              PreparedStatement.class.getClassLoader(),
              new Class<?>[] {PreparedStatement.class},
              (proxy, method, args) -> {
                if ("setString".equals(method.getName())) {
                  return null;
                }
                if ("executeQuery".equals(method.getName())) {
                  if (sql.contains("GET_LOCK")) {
                    return singleIntResultSet(1);
                  }
                  if (sql.contains("COUNT(*)")) {
                    return singleIntResultSet(userCount);
                  }
                  if (sql.contains("RELEASE_LOCK")) {
                    return singleIntResultSet(1);
                  }
                }
                if ("close".equals(method.getName())) {
                  return null;
                }
                return null;
              });
    }

    private static ResultSet singleIntResultSet(int value) {
      return (ResultSet)
          Proxy.newProxyInstance(
              ResultSet.class.getClassLoader(),
              new Class<?>[] {ResultSet.class},
              (proxy, method, args) ->
                  switch (method.getName()) {
                    case "next" -> true;
                    case "getInt" -> value;
                    case "close" -> null;
                    default -> null;
                  });
    }
  }
}