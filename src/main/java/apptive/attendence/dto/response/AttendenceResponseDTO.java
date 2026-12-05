package apptive.attendence.dto.response;

import java.time.LocalDate;

public record AttendenceResponseDTO (
    Long userId,
    LocalDate scheduleDate,
    String title,
    Boolean attend,
    String reason,
    Integer penalty
) {}