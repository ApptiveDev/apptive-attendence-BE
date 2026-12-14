package apptive.attendence.dto.response;

import apptive.attendence.entity.*;

import java.time.LocalDate;

public record AttendenceResponseDTO (
    Long userId,
    String userName,
    LocalDate scheduleDate,
    String title,
    AttendStatus attend,
    String reason,
    Integer penalty
) { }