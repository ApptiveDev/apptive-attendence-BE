package apptive.attendence.dto.response;

public record PenaltyDTO (
        Long id,
        Integer penalty,
        String reason,
        String notes
) {}
