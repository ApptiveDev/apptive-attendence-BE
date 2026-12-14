package apptive.attendence.dto.service;

import apptive.attendence.entity.AttendStatus;

public record UpdateAttendDTO (
        AttendStatus status,
        String reason,
        String evidenceKey
) {}
