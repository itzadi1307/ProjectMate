import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class PasswordUtil {

    private static final String ALGORITHM = "SHA-256";

    /**
     * Hashes a password with a newly generated salt.
     * Format returned: "hashHex:saltHex"
     */
    public static String hashPassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        byte[] salt = generateSalt();
        String saltHex = bytesToHex(salt);
        String hashHex = digest(password, salt);
        return hashHex + ":" + saltHex;
    }

    /**
     * Verifies a raw password against stored "hashHex:saltHex" or legacy single-hash.
     */
    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isEmpty()) {
            return false;
        }

        if (storedHash.contains(":")) {
            String[] parts = storedHash.split(":");
            if (parts.length != 2) return false;
            String expectedHash = parts[0];
            byte[] salt = hexToBytes(parts[1]);
            String computedHash = digest(rawPassword, salt);
            return expectedHash.equals(computedHash);
        } else {
            // Backward compatibility for raw SHA-256 hash without salt
            String computed = digestNoSalt(rawPassword);
            return storedHash.equalsIgnoreCase(computed);
        }
    }

    private static byte[] generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        return salt;
    }

    private static String digest(String password, byte[] salt) {
        try {
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            md.update(salt);
            byte[] hashed = md.digest(password.getBytes());
            return bytesToHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private static String digestNoSalt(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            byte[] hashed = md.digest(password.getBytes());
            return bytesToHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                                 + Character.digit(hex.charAt(i+1), 16));
        }
        return data;
    }
}
