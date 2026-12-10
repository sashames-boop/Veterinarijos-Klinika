package lt.veterinarija.app.ui;

import java.util.*;

import android.content.Context;
import lt.veterinarija.app.R;
import lt.veterinarija.app.model.ApiModels.RatingSummary;

public final class Labels {
    private Labels() {
    }

    public static final String[] PET_TYPES = {"DOG", "CAT", "RABBIT", "FISH", "MOUSE", "BIRD", "REPTILE", "HAMSTER", "GUINEA", "OTHER"};
    public static final String[] PET_SIZES = {"SMALL", "MEDIUM", "LARGE"};
    public static final String[] SERVICE_TYPES = {"VETERINARY", "GROOMING", "WALKING", "PET_SITTING", "PET_HOTEL", "OTHER"};
    public static final String[] LOCATIONS = {"AT_COMPANY", "AT_CLIENT", "OUTDOORS"};
    public static final String[] DAYS = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"};
    public static final String[] STATUSES = {"PENDING", "CONFIRMED", "IN_PROGRESS", "COMPLETED", "CANCELLED"};

    public static class Choice {
        public final String code, label;

        public Choice(String code, String label) {
            this.code = code;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static String name(Context context, String code) {
        if (code == null)
            return "–";
        int resource = switch (code) {
            case "CLIENT" -> R.string.label_client;
            case "VET" -> R.string.label_vet;
            case "GROOMER" -> R.string.label_groomer;
            case "DOG" -> R.string.label_dog;
            case "CAT" -> R.string.label_cat;
            case "RABBIT" -> R.string.label_rabbit;
            case "FISH" -> R.string.label_fish;
            case "MOUSE" -> R.string.label_mouse;
            case "BIRD" -> R.string.label_bird;
            case "REPTILE" -> R.string.label_reptile;
            case "HAMSTER" -> R.string.label_hamster;
            case "GUINEA" -> R.string.label_guinea;
            case "OTHER" -> R.string.label_other;
            case "SMALL" -> R.string.label_small;
            case "MEDIUM" -> R.string.label_medium;
            case "LARGE" -> R.string.label_large;
            case "VETERINARY" -> R.string.label_veterinary;
            case "GROOMING" -> R.string.label_grooming;
            case "WALKING" -> R.string.label_walking;
            case "PET_SITTING" -> R.string.label_pet_sitting;
            case "PET_HOTEL" -> R.string.label_pet_hotel;
            case "AT_COMPANY" -> R.string.label_at_company;
            case "AT_CLIENT" -> R.string.label_at_client;
            case "OUTDOORS" -> R.string.label_outdoors;
            case "PENDING" -> R.string.label_pending;
            case "CONFIRMED" -> R.string.label_confirmed;
            case "IN_PROGRESS" -> R.string.label_in_progress;
            case "COMPLETED" -> R.string.label_completed;
            case "CANCELLED" -> R.string.label_cancelled;
            case "CREATED" -> R.string.label_created;
            case "ACCEPTED" -> R.string.label_accepted;
            case "RESOLVED" -> R.string.label_resolved;
            case "EMPLOYEE" -> R.string.label_employee;
            case "COMPANY" -> R.string.label_company;
            case "MONDAY" -> R.string.label_monday;
            case "TUESDAY" -> R.string.label_tuesday;
            case "WEDNESDAY" -> R.string.label_wednesday;
            case "THURSDAY" -> R.string.label_thursday;
            case "FRIDAY" -> R.string.label_friday;
            case "SATURDAY" -> R.string.label_saturday;
            case "SUNDAY" -> R.string.label_sunday;
            case "name" -> R.string.label_name;
            case "price" -> R.string.label_price;
            case "priceDesc" -> R.string.label_price_desc;
            case "distance" -> R.string.label_distance;
            case "rating" -> R.string.label_rating;
            case "popularity" -> R.string.label_popularity;
            default -> 0;
        };
        return resource == 0 ? code : context.getString(resource);
    }

    public static String text(Object value) {
        return value == null || value.toString().trim().isEmpty() ? "–" : value.toString();
    }

    public static String date(String value) {
        return value == null ? "–" : value.replace('T', ' ').replaceAll("(\\.\\d+)?$", "");
    }

    public static String rating(Context context, Double average, long count) {
        return average == null ? context.getString(R.string.not_rated) : context.getString(R.string.rating_summary, average, count);
    }

    public static String rating(Context context, RatingSummary value) {
        return value == null ? context.getString(R.string.not_rated) : rating(context, value.average, value.count);
    }

    public static String names(Context context, List<String> codes) {
        List<String> values = new ArrayList<>();
        for (String code : codes)
            values.add(name(context, code));
        return String.join(", ", values);
    }
}
