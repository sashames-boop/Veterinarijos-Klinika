package hibernate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import models.Registration;
import models.RegistrationStatus;
import models.WorkSchedule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public final class RegistrationAvailability {
    private RegistrationAvailability() {}

    // senoms reg. be rysio nustatomas laikas 30min
    public static int durationMinutes(Registration registration) {
        return registration.getService() == null ? 30 : registration.getService().getDurationMinutes();
    }

    public static void check(EntityManager em, Integer employeeId, String date, String time, int durationMinutes, Integer excludedRegistrationId) {
        check(em, employeeId, date, time, durationMinutes, excludedRegistrationId, LockModeType.PESSIMISTIC_READ);
    }

    public static void check(EntityManager em, Integer employeeId, String date, String time,
                             int durationMinutes, Integer excludedRegistrationId, LockModeType lockMode) {
        LocalDate day = LocalDate.parse(date);
        LocalTime start = LocalTime.parse(time);
        List<WorkSchedule> schedules = em.createQuery("SELECT w FROM WorkSchedule w "
                        + "WHERE w.employee.id = :employeeId AND w.dayOfWeek = :dayOfWeek", WorkSchedule.class)
                .setParameter("employeeId", employeeId).setParameter("dayOfWeek", day.getDayOfWeek())
                .setLockMode(lockMode).getResultList();
        if (schedules.isEmpty()) {
            throw new IllegalArgumentException("The employee does not work on the selected day.");
        }
        WorkSchedule schedule = schedules.getFirst();
        if (start.isBefore(schedule.getStartTime()) || !start.isBefore(schedule.getEndTime())) {
            throw new IllegalArgumentException("Registration must start within the employee's working hours.");
        }

        List<Registration> registrations = em.createQuery("SELECT r FROM Registration r LEFT JOIN FETCH r.service "
                        + "WHERE (r.vet.id = :employeeId OR r.groomer.id = :employeeId) "
                        + "AND (r.cancelled = false OR r.cancelled IS NULL)", Registration.class)
                .setParameter("employeeId", employeeId).setLockMode(lockMode).getResultList();
        checkCapacity(schedule.getCapacity(), registrations, day.atTime(start), durationMinutes, excludedRegistrationId);
    }

    static void checkCapacity(int capacity, List<Registration> registrations, LocalDateTime start, int durationMinutes, Integer excludedRegistrationId) {
        if (capacity <= 0 || durationMinutes <= 0) {
            throw new IllegalArgumentException("Schedule capacity and service duration must be greater than 0.");
        }
        LocalDateTime end = start.plusMinutes(durationMinutes);
        List<LocalDateTime[]> intervals = new ArrayList<>();
        List<LocalDateTime> points = new ArrayList<>();
        points.add(start);
        for (Registration registration : registrations) {
            if (registration.isCancelled() || registration.getStatus() == RegistrationStatus.COMPLETED || registration.getId() != null && registration.getId().equals(excludedRegistrationId)) continue;
            LocalDateTime existingStart;
            try {
                existingStart = LocalDate.parse(registration.getDate()).atTime(LocalTime.parse(registration.getTime()));
            } catch (DateTimeParseException | NullPointerException e) {
                throw new IllegalArgumentException("An existing registration has an invalid date or time. Correct it first.");
            }
            int existingDuration = durationMinutes(registration);
            if (existingDuration <= 0) throw new IllegalArgumentException("An existing service has an invalid duration.");
            LocalDateTime existingEnd = existingStart.plusMinutes(existingDuration);
            if (!existingStart.isBefore(end) || !existingEnd.isAfter(start)) continue;
            intervals.add(new LocalDateTime[]{existingStart, existingEnd});
            if (existingStart.isAfter(start)) points.add(existingStart);
        }

        for (LocalDateTime point : points) {
            long count = intervals.stream().filter(interval ->
                    !interval[0].isAfter(point) && interval[1].isAfter(point)).count();
            if (count >= capacity) {
                throw new IllegalArgumentException("The employee's animal capacity is reached at this time.");
            }
        }
    }
}
