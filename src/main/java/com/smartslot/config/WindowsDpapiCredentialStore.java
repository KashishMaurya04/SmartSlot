package com.smartslot.config;

import com.sun.jna.platform.win32.Crypt32Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Protects secrets with Windows DPAPI ({@code CryptProtectData}/{@code CryptUnprotectData})
 * scoped to the current Windows user. Ciphertext is stored as opaque files under the
 * SmartSlot local application data directory — never as plaintext.
 */
public final class WindowsDpapiCredentialStore implements SecureCredentialStore {

    private static final Logger log = LoggerFactory.getLogger(WindowsDpapiCredentialStore.class);

    private final Path secretsDirectory;

    public WindowsDpapiCredentialStore(Path secretsDirectory) {
        this.secretsDirectory = secretsDirectory;
    }

    @Override
    public boolean isAvailable() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (!os.contains("win")) {
            return false;
        }
        try {
            byte[] probe = Crypt32Util.cryptProtectData("smartslot-dpapi-probe".getBytes(StandardCharsets.UTF_8));
            byte[] roundTrip = Crypt32Util.cryptUnprotectData(probe);
            return roundTrip != null && roundTrip.length > 0;
        } catch (Throwable ex) {
            log.warn("Windows DPAPI credential store unavailable: {}", ex.toString());
            return false;
        }
    }

    @Override
    public String mechanismDescription() {
        return "Windows DPAPI (current user)";
    }

    @Override
    public void store(String logicalKey, char[] password) throws CredentialStoreException {
        if (password == null) {
            throw new CredentialStoreException("Password is required to store credentials.");
        }
        byte[] plain = null;
        byte[] protectedBytes = null;
        try {
            plain = charsToBytes(password);
            protectedBytes = Crypt32Util.cryptProtectData(plain);
            Path target = secretPath(logicalKey);
            Files.createDirectories(secretsDirectory);
            Files.write(target, protectedBytes);
            log.info("Stored protected database credential via DPAPI (key present=true)");
        } catch (Exception ex) {
            throw new CredentialStoreException("Unable to protect and store database password with DPAPI.", ex);
        } finally {
            wipe(plain);
            wipe(protectedBytes);
        }
    }

    @Override
    public Optional<char[]> retrieve(String logicalKey) throws CredentialStoreException {
        Path target = secretPath(logicalKey);
        if (!Files.isRegularFile(target)) {
            return Optional.empty();
        }
        byte[] protectedBytes = null;
        byte[] plain = null;
        try {
            protectedBytes = Files.readAllBytes(target);
            plain = Crypt32Util.cryptUnprotectData(protectedBytes);
            if (plain == null || plain.length == 0) {
                return Optional.empty();
            }
            return Optional.of(bytesToChars(plain));
        } catch (IOException ex) {
            throw new CredentialStoreException("Unable to read protected credential file.", ex);
        } catch (Exception ex) {
            throw new CredentialStoreException("Unable to unprotect database password with DPAPI.", ex);
        } finally {
            wipe(protectedBytes);
            wipe(plain);
        }
    }

    @Override
    public void delete(String logicalKey) throws CredentialStoreException {
        try {
            Files.deleteIfExists(secretPath(logicalKey));
        } catch (IOException ex) {
            throw new CredentialStoreException("Unable to delete protected credential file.", ex);
        }
    }

    private Path secretPath(String logicalKey) {
        String safe = logicalKey.replaceAll("[^a-zA-Z0-9._-]", "_");
        return secretsDirectory.resolve(safe + ".dpapi");
    }

    private static byte[] charsToBytes(char[] chars) {
        byte[] bytes = new String(chars).getBytes(StandardCharsets.UTF_8);
        return bytes;
    }

    private static char[] bytesToChars(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8).toCharArray();
    }

    private static void wipe(byte[] data) {
        if (data != null) {
            Arrays.fill(data, (byte) 0);
        }
    }
}
