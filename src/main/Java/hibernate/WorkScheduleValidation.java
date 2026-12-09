package hibernate;
import java.time.DayOfWeek;
import java.time.LocalTime;

public final class WorkScheduleValidation {
    private WorkScheduleValidation() {}
    public static void validate(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, LocalTime breakStart, LocalTime breakEnd, int capacity) {
        if (dayOfWeek == null || startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("Choose a day and working hours where start is before end.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0.");
        }
        if ((breakStart == null && breakEnd != null) || (breakStart != null && breakEnd == null)) {
            throw new IllegalArgumentException("Enter both break times or leave both empty.");
        }
        if (breakStart != null && (!breakStart.isBefore(breakEnd)
                || breakStart.isBefore(startTime) || breakEnd.isAfter(endTime))) {
            throw new IllegalArgumentException("Break must start before it ends and fit within working hours.");
        }
        if (startTime.getNano() != 0 || endTime.getNano() != 0
                || (breakStart != null && breakStart.getNano() != 0) || (breakEnd != null && breakEnd.getNano() != 0)) {
            throw new IllegalArgumentException("Times cannot contain fractional seconds.");
        }
    }
}
