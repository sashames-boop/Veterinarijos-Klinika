package lt.veterinarija.app.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Android DTO atitinka web. Datos ner JPA objektai
public final class ApiModels {
    private ApiModels() {
    }

    public static class User {
        public int id;
        public String type, name, phone, username, email, specialization;
        public boolean blocked;

        public boolean isClient() {
            return "CLIENT".equals(type);
        }

        public boolean isEmployee() {
            return "VET".equals(type) || "GROOMER".equals(type);
        }

        public boolean isMobileUser() {
            return !blocked && (isClient() || isEmployee());
        }
    }

    public static class Pet {
        public int id, age;
        public double weight;
        public String name, type, ownerName;
        public Integer ownerId;

        @Override
        public String toString() {
            return name + " (" + type + ")";
        }
    }

    public static class Employee {
        public int id;
        public String name, type, specialization, city, companyName;
        public Integer companyId;

        @Override
        public String toString() {
            return name;
        }
    }

    public static class Company {
        public int id;
        public String name, city, address;
        public boolean active;
        public Double latitude, longitude;

        @Override
        public String toString() {
            return name;
        }
    }

    public static class CareService {
        public int id, durationMinutes, companyId;
        public String name, description, type, companyName, city, address, location;
        public double price;
        public boolean active;
        public Double distanceKm, rating;
        public long reviewCount, popularity;
        public Boolean available;
        public List<String> petTypes = new ArrayList<>(), petSizes = new ArrayList<>();
        public List<Employee> employees = new ArrayList<>();
    }

    public static class Availability {
        public int employeeId;
        public String employeeName, date;
        public List<String> times = new ArrayList<>();
    }

    public static class Registration {
        public int id;
        public String date, time, clientName, petName, specialistName, specialistType, serviceName, petSize, status;
        public String serviceType;
        public Integer clientId, petId, specialistId, serviceId;
        public boolean confirmed, cancelled;
        public String startedAt, finishedAt, actions;
        public Double distanceKm;
        public Boolean fed;

        public boolean isWorker(User user) {
            return user != null && user.isEmployee() && specialistId != null && specialistId == user.id;
        }

        public boolean isOwner(User user) {
            return user != null && user.isClient() && clientId != null && clientId == user.id;
        }

        public boolean canCancel() {
            return "PENDING".equals(status) || "CONFIRMED".equals(status);
        }
    }

    public static class Execution {
        public int registrationId;
        public String status, startedAt, finishedAt, actions;
        public Double distanceKm;
        public Boolean fed;
    }

    public static class Message {
        public int id, registrationId, senderId;
        public String senderName, text, sentAt, editedAt, readAt;
        public boolean unread, deleted;
        public Map<String, String> readAtByUser;
    }

    public static class Photo {
        public int id, registrationId, uploadedById;
        public String uploadedByName, url, createdAt;
    }

    public static class Incident {
        public int id, registrationId;
        public String comment, status, createdAt, modifiedAt;
    }

    public static class Review {
        public int id, registrationId, authorId, rating;
        public String authorName, target, comment, createdAt;
        public Integer targetUserId, targetCompanyId, targetPetId, petRating;
        public boolean active;
    }

    public static class RatingSummary {
        public Double average;
        public long count;
    }

    public static class BookingRatings {
        public RatingSummary employee, company, client, pet;
    }

    public static class Comment {
        public int id, authorId;
        public Integer companyId, employeeId, parentId;
        public String authorName, text, createdAt, editedAt;
        public boolean deleted;
    }

    public static class WorkSchedule {
        public int id, employeeId, capacity;
        public String dayOfWeek, startTime, endTime, breakStart, breakEnd;
    }

    public static class Count {
        public long count;
    }
}
