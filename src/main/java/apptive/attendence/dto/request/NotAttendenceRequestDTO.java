package apptive.attendence.dto.request;

public record NotAttendenceRequestDTO (
        Long userId,
        Long scheduleId,
        String reason
) {}
