package apptive.attendence.service;

import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.entity.*;
import apptive.attendence.exception.AttendenceNotFoundException;
import apptive.attendence.exception.ScheduleNotFoundException;
import apptive.attendence.exception.UserNotFoundException;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttendService {

    private final AttendenceRepository attendenceRepository;
    private final ScheduleRepository scheduleRepository;
    private final UsersRepository usersRepository;

    public String uploadAbsentProveDocument(Long absentId, MultipartFile file) {
        Attendence attendence = attendenceRepository.findById(absentId);

        if (attendence == null) {
            throw new AttendenceNotFoundException();
        }

        // Presigned URL로 저장 전 임시 처리
        String fileKey = UUID.randomUUID().toString();
        attendence.setEvidenceURL(fileKey);
        attendenceRepository.save(attendence);
        return fileKey;
    }

    public String uploadNotAttendenceReason(NotAttendenceRequestDTO notAttendenceRequestDTO) {
        Schedule schedule = scheduleRepository.findById(notAttendenceRequestDTO.scheduleId()).orElseThrow(ScheduleNotFoundException::new);
        Users user = usersRepository.findById(notAttendenceRequestDTO.userId()).orElseThrow(UserNotFoundException::new);

        Attendence attendence = Attendence.builder()
                .absentReason(notAttendenceRequestDTO.reason())
                .users(user)
                .schedule(schedule)
                .attendence(false)
                .build();

        attendenceRepository.save(attendence);
        return "사유 제출 확인";
    }

    public List<AttendenceResponseDTO> AttendenceList(Long userId) {
        List<Attendence> attendences = attendenceRepository.findByUsersId(userId);
        List<AttendenceResponseDTO> attendenceResponseDTOS = new ArrayList<>();

        for (Attendence attendence : attendences) {
            Schedule schedule = attendence.getSchedule();
            String reason = attendence.getAbsentReason();
            Integer penalty = 0;

            if (reason == null) {
                penalty = schedule.getNonPermissionPenalty();
            } else {
                penalty = schedule.getPermissionPenalty();
            }

            attendenceResponseDTOS.add(
                    new AttendenceResponseDTO(
                            userId, schedule.getScheduleDate(), schedule.getTitle(),
                            attendence.getAttendence(),attendence.getAbsentReason(), penalty
                    )
            );
        }
        return attendenceResponseDTOS;
    }
}
