package apptive.attendence.dto.request;

public record NotAttendenceRequestDTO (
        Long scheduleId,
        String reason
) {}
