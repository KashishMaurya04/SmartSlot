package com.smartslot.service;

import com.smartslot.dao.UserDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.exception.AuthenticationException;
import com.smartslot.model.UserAccount;
import com.smartslot.model.enums.UserRole;
import com.smartslot.model.enums.UserStatus;
import com.smartslot.security.LoginThrottle;
import com.smartslot.security.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationServiceTest {

  private PasswordHasher hasher;
  private LoginThrottle throttle;
  private StubUserDao userDao;
  private AuthenticationService service;

  @BeforeEach
  void setUp() {
    hasher = new PasswordHasher(PasswordHasher.MIN_ITERATIONS);
    throttle = new LoginThrottle();
    userDao = new StubUserDao();
    TransactionManager transactionManager =
        new TransactionManager(OfflineJdbcProxies::shellConnection);
    service = new AuthenticationService(transactionManager, userDao, hasher, throttle);
  }

  @Test
  void authenticate_successForActiveAdmin() {
    char[] password = "valid-pass-15chars".toCharArray();
    String hash = hasher.hash(password);
    userDao.users.put(
        "admin",
        account(1L, "admin", hash, UserRole.ADMIN, UserStatus.ACTIVE));

    AuthenticatedUser principal = service.authenticate("admin", password.clone());

    assertEquals("admin", principal.getUsername());
    assertEquals(UserRole.ADMIN, principal.getRole());
    assertEquals(0, throttle.failureCount("admin"));
  }

  @Test
  void authenticate_wrongPasswordUsesGenericMessage() {
    char[] password = "valid-pass-15chars".toCharArray();
    char[] wrong = "wrong-pass-15chars".toCharArray();
    userDao.users.put(
        "admin",
        account(1L, "admin", hasher.hash(password), UserRole.ADMIN, UserStatus.ACTIVE));

    AuthenticationException ex =
        assertThrows(AuthenticationException.class, () -> service.authenticate("admin", wrong));
    assertEquals(AuthenticationService.GENERIC_INVALID_CREDENTIALS, ex.getMessage());
    assertEquals(1, throttle.failureCount("admin"));
  }

  @Test
  void authenticate_unknownUserStillVerifiesPassword() {
    char[] password = "valid-pass-15chars".toCharArray();
    long blankRejectMs = timeFailedLogin(" ", password.clone());
    long unknownUserMs = timeFailedLogin("ghost", password.clone());
    assertTrue(
        unknownUserMs > blankRejectMs,
        "unknown user should spend PBKDF2 time (unknown=" + unknownUserMs + "ms, blank=" + blankRejectMs + "ms)");
    assertEquals(1, throttle.failureCount("ghost"));
  }

  private long timeFailedLogin(String username, char[] password) {
    long start = System.nanoTime();
    assertThrows(AuthenticationException.class, () -> service.authenticate(username, password));
    return (System.nanoTime() - start) / 1_000_000L;
  }

  @Test
  void authenticate_rejectsDisabledAccount() {
    char[] password = "valid-pass-15chars".toCharArray();
    userDao.users.put(
        "admin",
        account(1L, "admin", hasher.hash(password), UserRole.ADMIN, UserStatus.DISABLED));

    AuthenticationException ex =
        assertThrows(AuthenticationException.class, () -> service.authenticate("admin", password.clone()));
    assertEquals(AuthenticationService.GENERIC_INVALID_CREDENTIALS, ex.getMessage());
  }

  @Test
  void authenticate_rejectsBlankUsernameOrPassword() {
    char[] password = "valid-pass-15chars".toCharArray();
    assertThrows(AuthenticationException.class, () -> service.authenticate(" ", password.clone()));
    assertThrows(AuthenticationException.class, () -> service.authenticate("admin", new char[0]));
    assertThrows(AuthenticationException.class, () -> service.authenticate(null, password.clone()));
  }

  private static UserAccount account(
      long id, String username, String hash, UserRole role, UserStatus status) {
    UserAccount account = new UserAccount();
    account.setId(id);
    account.setUsername(username);
    account.setPasswordHash(hash);
    account.setDisplayName("Display");
    account.setRole(role);
    account.setStatus(status);
    return account;
  }

  private static final class StubUserDao implements UserDao {
    private final Map<String, UserAccount> users = new HashMap<>();

    @Override
    public Optional<UserAccount> findByUsername(Connection c, String username) {
      return Optional.ofNullable(users.get(username));
    }

    @Override
    public Optional<UserAccount> findById(Connection c, long id) {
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
  }

  /** Minimal JDBC surface for {@link TransactionManager} in offline service tests. */
  static final class OfflineJdbcProxies {

    private OfflineJdbcProxies() {}

    static Connection shellConnection() {
      return (Connection)
          Proxy.newProxyInstance(
              Connection.class.getClassLoader(),
              new Class<?>[] {Connection.class},
              (proxy, method, args) ->
                  switch (method.getName()) {
                    case "getAutoCommit" -> true;
                    case "setAutoCommit", "commit", "rollback", "close" -> null;
                    case "isClosed" -> false;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "ShellConnection";
                    default -> null;
                  });
    }
  }
}