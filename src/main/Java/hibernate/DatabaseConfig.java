package hibernate;

import java.util.Map;

public class DatabaseConfig {
    private DatabaseConfig() {}

    public static Map<String, Object> getProperties() {
        String username = System.getenv("DB_USERNAME");
        String password = System.getenv("DB_PASSWORD");

        if (username == null || username.isBlank()) {
            throw new IllegalStateException("Set the DB_USERNAME environment variable before starting the application.");
        }
        if (password == null) {
            throw new IllegalStateException("Set the DB_PASSWORD environment variable before starting the application.");
        }

        return Map.of(
                "jakarta.persistence.jdbc.user", username,
                "jakarta.persistence.jdbc.password", password);
    }
}
