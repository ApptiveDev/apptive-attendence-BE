package apptive.attendence.service;

import apptive.attendence.dto.request.AbsentDocumentRequestDTO;
import apptive.attendence.dto.request.CodeDTO;
import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.PresignedURLDTO;
import apptive.attendence.dto.service.UpdateAttendDTO;
import apptive.attendence.entity.*;
import apptive.attendence.exception.AttendenceNotFoundException;
import apptive.attendence.exception.ScheduleNotFoundException;
import apptive.attendence.exception.UserNotFoundException;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.CodeRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URL;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AttendService {

    private final AttendenceRepository attendenceRepository;
    private final ScheduleRepository scheduleRepository;
    private final UsersRepository usersRepository;
    private final CodeRepository codeRepository;

    private final R2Service r2Service;

    public String checkCode(CodeDTO codeDTO, Long scheduleId, String userEmail) {
        Users user = usersRepository.findByEmail(userEmail).orElseThrow(UserNotFoundException::new);
        Code lastCode = codeRepository.findById(Code.CURRENT_ID).orElse(null);

        // 아직 코드가 생성된 적이 없는 경우
        if (lastCode == null) {
            return "생성된 출석 코드가 없습니다";
        }

        LocalDateTime expire = lastCode.getCreatedAt().plusSeconds(lastCode.getDuration());

        if (LocalDateTime.now().isAfter(expire)) {
            return "이미 만료된 코드입니다";
        } else if (!scheduleId.equals(lastCode.getScheduleId())) {
            return "해당 일정의 출석 코드가 아닙니다";
        } else if (!lastCode.getCode().equals(codeDTO.code())) {
            return "제시된 코드와 다릅니다";
        } else if (attendenceRepository.findByUsersIdAndScheduleIdAndDeleteAtIsNull(user.getId(), scheduleId) != null) {
            return "이미 출석 처리된 일정입니다";
        } else {
            Schedule schedule = scheduleRepository.findById(scheduleId).orElseThrow(
                    ScheduleNotFoundException::new
            );

            Attendence attendence = Attendence.builder()
                    .users(user)
                    .schedule(schedule)
                    .attendence(AttendStatus.PRESENT)
                    .build();

            attendenceRepository.save(attendence);
            return "출석에 성공하였습니다";
        }
    }

    public PresignedURLDTO uploadAbsentProveDocument(Long absentId, AbsentDocumentRequestDTO request, String userEmail) {
        Attendence attendence = attendenceRepository.findByIdAndDeleteAtIsNull(absentId);

        if (attendence == null || !attendence.getUsers().getEmail().equals(userEmail)) {
            throw new AttendenceNotFoundException();
        }

        String key = r2Service.createObjectKey(attendence.getId(), request.fileName());
        URL presignedURL = r2Service.generatePutPresignedURL(key, request.contentType());

        attendence.setEvidenceKey(key);
        attendenceRepository.save(attendence);

        return new PresignedURLDTO(presignedURL.toString());
    }

    public PresignedURLDTO getAbsentProveDocument(Long absentId, String userEmail) {
        Users user = usersRepository.findByEmail(userEmail).orElseThrow(UserNotFoundException::new);
        Attendence attendence = attendenceRepository.findByIdAndDeleteAtIsNull(absentId);

        if (attendence == null) {
            throw new AttendenceNotFoundException();
        }

        if (user.getRole() != Roles.ADMIN && !attendence.getUsers().getId().equals(user.getId())) {
            throw new AttendenceNotFoundException();
        }

        if (attendence.getEvidenceKey() == null) {
            throw new AttendenceNotFoundException();
        }

        URL presignedURL = r2Service.generateGetPresignedURL(attendence.getEvidenceKey());
        return new PresignedURLDTO(presignedURL.toString());
    }

    public String uploadNotAttendenceReason(NotAttendenceRequestDTO notAttendenceRequestDTO, String userEmail) {
        if (notAttendenceRequestDTO.reason() == null || notAttendenceRequestDTO.reason().isBlank()) {
            return "불참 사유를 입력해주세요";
        }

        Schedule schedule = scheduleRepository.findById(notAttendenceRequestDTO.scheduleId()).orElseThrow(ScheduleNotFoundException::new);
        Users user = usersRepository.findByEmail(userEmail).orElseThrow(UserNotFoundException::new);

        Attendence attendence = attendenceRepository.findByUsersIdAndScheduleIdAndDeleteAtIsNull(user.getId(), schedule.getId());

        if (attendence != null && attendence.getAttendence() == AttendStatus.PRESENT) {
            return "이미 출석 처리된 일정입니다";
        } else if (attendence != null) {
            attendence.updateAttendence(new UpdateAttendDTO(
                    AttendStatus.PERMITTED_ABSENT,
                    notAttendenceRequestDTO.reason(),
                    attendence.getEvidenceKey()
            ));
        } else {
            attendence = Attendence.builder()
                    .absentReason(notAttendenceRequestDTO.reason())
                    .users(user)
                    .schedule(schedule)
                    .attendence(AttendStatus.PERMITTED_ABSENT)
                    .build();
        }

        attendenceRepository.save(attendence);
        return "사유 제출 확인";
    }

    public List<AttendenceResponseDTO> AttendenceList(String userEmail) {
        Users user = usersRepository.findByEmail(userEmail).orElseThrow(UserNotFoundException::new);
        Long userId = user.getId();
        List<Attendence> attendences = attendenceRepository.findByUsersIdAndDeleteAtIsNull(userId);
        List<AttendenceResponseDTO> attendenceResponseDTOS = new ArrayList<>();

        for (Attendence attendence : attendences) {
            Schedule schedule = attendence.getSchedule();
            Integer penalty = 0;

            if (attendence.getAttendence() == AttendStatus.PERMITTED_ABSENT) {
                penalty = schedule.getPermissionPenalty();
            } else if (attendence.getAttendence() == AttendStatus.NON_PERMITTED_ABSENT) {
                penalty = schedule.getNonPermissionPenalty();
            }

            attendenceResponseDTOS.add(
                    new AttendenceResponseDTO(
                            userId, user.getName(), schedule.getScheduleDate(), schedule.getTitle(),
                            attendence.getAttendence(),attendence.getAbsentReason(), penalty
                    )
            );
        }
        return attendenceResponseDTOS;
    }

    @Transactional
    public void checkAttendence(Long scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId).orElse(null);
        if (schedule == null || schedule.getScheduleDate() == null || schedule.getEndTime() == null) {
            return;
        }

        LocalDateTime endAt = LocalDateTime.of(schedule.getScheduleDate(), schedule.getEndTime());

        Set<Long> respondedUserIds = new HashSet<>();
        for (Attendence attendence : attendenceRepository.findByScheduleId(schedule.getId())) {
            respondedUserIds.add(attendence.getUsers().getId());
        }

        List<Attendence> absents = new ArrayList<>();
        for (Users user : usersRepository.findAll()) {
            if (respondedUserIds.contains(user.getId())) {
                continue;
            }

            if (user.getRegistrationDate() != null && user.getRegistrationDate().isAfter(endAt)) {
                continue;
            }

            absents.add(Attendence.builder()
                    .users(user)
                    .schedule(schedule)
                    .attendence(AttendStatus.NON_PERMITTED_ABSENT)
                    .build());
        }

        attendenceRepository.saveAll(absents);
    }
}
