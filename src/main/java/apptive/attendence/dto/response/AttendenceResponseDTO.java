package apptive.attendence.dto.response;

import apptive.attendence.entity.AttendStatus;

import java.time.LocalDate;

public record AttendenceResponseDTO (
    Long userId,
    LocalDate scheduleDate,
    String title,
    AttendStatus attend,
    String reason,
    Integer penalty
) {}