package net.swordie.webapi;

import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class ServiceKey {

    private ServiceKey() {
    }

    public static void check(String configured, String given) {
        if (configured == null || configured.isBlank()) {
            throw new NotFoundException("Not found.");
        }
        if (given == null || given.isEmpty() || !matches(configured.trim(), given)) {
            throw new ForbiddenException("Invalid service key.");
        }
    }

    static boolean matches(String configured, String given) {
        return MessageDigest.isEqual(digest(configured), digest(given));
    }

    private static byte[] digest(String key) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing from this Java", e);
        }
    }
}
