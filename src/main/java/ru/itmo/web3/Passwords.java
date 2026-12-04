package ru.itmo.web3;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;
import java.util.Base64;

final class Passwords {
    private static final Base64.Encoder ENCODER = Base64.getEncoder();

    static String create(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return ENCODER.encodeToString(salt) + ":" + ENCODER.encodeToString(derive(password, salt));
    }

    static boolean matches(String password, String digest) {
        String[] parts = digest.split(":");
        byte[] computed = derive(password, Base64.getDecoder().decode(parts[0]));
        return MessageDigest.isEqual(computed, Base64.getDecoder().decode(parts[1]));
    }

    private static byte[] derive(String password, byte[] salt) {
        var spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        } finally {
            spec.clearPassword();
        }
    }
}
