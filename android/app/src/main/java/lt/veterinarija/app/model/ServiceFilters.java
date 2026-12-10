package lt.veterinarija.app.model;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class ServiceFilters {
    private ServiceFilters() {
    }

    public static void validate(Map<String, String> values) {

        range(values, "minPrice", "maxPrice", false);
        range(values, "minDurationMinutes", "maxDurationMinutes", true);

        boolean lat = present(values, "latitude"), lon = present(values, "longitude");

        if (lat != lon)
            throw new IllegalArgumentException("Enter both coordinates.");

        if (lat && (Math.abs(number(values, "latitude")) > 90 || Math.abs(number(values, "longitude")) > 180))
            throw new IllegalArgumentException("Coordinates are outside the valid range.");

        if (present(values, "maxDistanceKm") && (!lat || number(values, "maxDistanceKm") < 0))
            throw new IllegalArgumentException("The distance filter requires coordinates and a nonnegative radius.");

        if ("distance".equals(values.get("sort")) && !lat)
            throw new IllegalArgumentException("Coordinates are required when sorting by distance.");

        if (present(values, "minRating") && (number(values, "minRating") < 0 || number(values, "minRating") > 5))
            throw new IllegalArgumentException("The minimum rating must be between 0 and 5.");

        boolean date = present(values, "date"), time = present(values, "time");

        if (date != time || present(values, "available") && !date)
            throw new IllegalArgumentException("Provide both date and time for availability.");
        try {
            if (date) {
                LocalDate.parse(values.get("date"));
                LocalTime.parse(values.get("time"));
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid date or time.");
        }
    }

    private static boolean present(Map<String, String> values, String key) {
        return values.get(key) != null && !values.get(key).trim().isEmpty();
    }

    private static double number(Map<String, String> values, String key) {
        try {
            double value = Double.parseDouble(values.get(key));
            if (!Double.isFinite(value))
                throw new NumberFormatException();
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid numeric value: " + key);
        }
    }

    private static void range(Map<String, String> values, String min, String max, boolean integer) {
        Double low = present(values, min) ? number(values, min) : null, high = present(values, max) ? number(values, max) : null;
        if (low != null && (integer ? low <= 0 || low != Math.floor(low) : low < 0) ||
                high != null && (integer ? high <= 0 || high != Math.floor(high) : high < 0) || low != null && high != null && low > high)
            throw new IllegalArgumentException("Invalid price or duration range.");
    }
}
