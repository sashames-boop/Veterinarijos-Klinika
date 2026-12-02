package security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;

public final class Passwords {

    private static final BCryptPasswordEncoder ENCODER =
            new BCryptPasswordEncoder();

    private Passwords() {}

    public static String hash(String rawPassword) {
        validate(rawPassword);
        return ENCODER.encode(rawPassword);
    }

    public static boolean matches(String rawPassword, String passwordHash) {
        if (rawPassword == null || passwordHash == null) {
            return false;
        }

        if (!passwordHash.startsWith("$2a$")
                && !passwordHash.startsWith("$2b$")
                && !passwordHash.startsWith("$2y$")) {
            return false;
        }

        try {
            return ENCODER.matches(rawPassword, passwordHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Slaptažodis negali būti tuščias."
            );
        }

        if (rawPassword.length() < 6) {
            throw new IllegalArgumentException(
                    "Slaptažodį turi sudaryti bent 6 simboliai."
            );
        }

        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Slaptažodis negali būti ilgesnis nei 72 baitai."
            );
        }
    }
}