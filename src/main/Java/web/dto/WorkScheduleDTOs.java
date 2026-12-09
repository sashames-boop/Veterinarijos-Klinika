package web.dto;
import jakarta.validation.constraints.*;
import java.time.DayOfWeek;
import java.time.LocalTime;

public class WorkScheduleDTOs {
    private WorkScheduleDTOs() {}
    public record ScheduleRequest(@NotNull DayOfWeek dayOfWeek, @NotNull LocalTime startTime,
            @NotNull LocalTime endTime, LocalTime breakStart, LocalTime breakEnd, @Min(1) int capacity) {}
    public record ScheduleResponse(Integer id, Integer employeeId, DayOfWeek dayOfWeek, LocalTime startTime,
            LocalTime endTime, LocalTime breakStart, LocalTime breakEnd, int capacity) {}
}
