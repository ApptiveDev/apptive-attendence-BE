package apptive.attendence.dto.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record AdminUpdateAttendenceResponseDTO (
        @JsonUnwrapped AttendenceResponseDTO attendence,
        String presignedURL
) {}
