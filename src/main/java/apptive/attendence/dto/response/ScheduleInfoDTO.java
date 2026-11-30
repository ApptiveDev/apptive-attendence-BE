package apptive.attendence.dto.response;

import apptive.attendence.entity.Schedule;

import java.time.LocalDate;

public record ScheduleInfoDTO (
   Long scheduleId,
   LocalDate scheduleDate,
   String title
) {
    public static ScheduleInfoDTO fromSchedule(Schedule schedule) {
        return new ScheduleInfoDTO(
            schedule.getId(),
            schedule.getScheduleDate(),
            schedule.getTitle()
        );
    }
}
