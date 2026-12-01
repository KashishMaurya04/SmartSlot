package com.smartslot.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyTest {

  @Test
  void validate_acceptsMinimumLengthPassword() {
    char[] password = "exactly-15-chars".toCharArray();
    try {
      assertDoesNotThrow(() -> PasswordPolicy.validate(password));
      assertEquals(16, password.length);
    } finally {
      PasswordHasher.clear(password);
    }
  }

  @Test
  void validate_rejectsTooShort() {
    char[] shortPass = "only-14-chars".toCharArray();
    try {
      IllegalArgumentException ex =
          assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validate(shortPass));
      assertTrueMessageContains(ex, String.valueOf(PasswordPolicy.MIN_LENGTH));
    } finally {
      PasswordHasher.clear(shortPass);
    }
  }

  @Test
  void validate_doesNotTrimPassword_lengthIncludesWhitespace() {
    char[] spaced = "  padded-pass-15  ".toCharArray();
    try {
      assertDoesNotThrow(() -> PasswordPolicy.validate(spaced));
      assertEquals(18, spaced.length);
    } finally {
      PasswordHasher.clear(spaced);
    }
  }

  @Test
  void validate_rejectsOnlyWhitespaceDespiteLength() {
    char[] blanks = (" ".repeat(PasswordPolicy.MIN_LENGTH)).toCharArray();
    try {
      assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validate(blanks));
    } finally {
      PasswordHasher.clear(blanks);
    }
  }

  @Test
  void validate_rejectsNullPassword() {
    assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validate(null));
  }

  @Test
  void validate_rejectsAboveMaxLength() {
    char[] tooLong = ("a".repeat(PasswordPolicy.MAX_LENGTH + 1)).toCharArray();
    try {
      assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validate(tooLong));
    } finally {
      PasswordHasher.clear(tooLong);
    }
  }

  @Test
  void validateUsername_trimsForLengthAndCharset() {
    assertDoesNotThrow(() -> PasswordPolicy.validateUsername("  admin.user  "));
    assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validateUsername("ab"));
    assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validateUsername("bad name"));
    assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validateUsername(null));
  }

  @Test
  void validateDisplayName_requiresNonBlankAndBounded() {
    assertDoesNotThrow(() -> PasswordPolicy.validateDisplayName("Administrator"));
    assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validateDisplayName(" "));
    assertThrows(
        IllegalArgumentException.class,
        () -> PasswordPolicy.validateDisplayName("x".repeat(129)));
  }

  private static void assertTrueMessageContains(IllegalArgumentException ex, String fragment) {
    if (!ex.getMessage().contains(fragment)) {
      throw new AssertionError("Expected message to contain '" + fragment + "' but was: " + ex.getMessage());
    }
  }
}