package apptive.attendence.dto.request;

import apptive.attendence.entity.AttendStatus;

import java.time.LocalDate;

public record UpdateAttendenceDTO (
        AttendStatus attend,
        String reason,
        AbsentDocumentRequestDTO document
) {}
