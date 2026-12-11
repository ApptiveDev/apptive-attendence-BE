package apptive.attendence.service;

import apptive.attendence.dto.request.AbsentDocumentRequestDTO;
import apptive.attendence.dto.request.CodeDTO;
import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.PresignedURLDTO;
import apptive.attendence.entity.*;
import apptive.attendence.exception.AttendenceNotFoundException;
import apptive.attendence.exception.ScheduleNotFoundException;
import apptive.attendence.exception.UserNotFoundException;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.CodeRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URL;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttendService {

    private final AttendenceRepository attendenceRepository;
    private final ScheduleRepository scheduleRepository;
    private final UsersRepository usersRepository;
    private final CodeRepository codeRepository;

    private final S3Presigner r2Presigner;

    @Value("${R2_BUCKET_NAME}")
    private String bucketName;

    private final Integer presignedUrlDuration = 3600;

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
        } else if (!lastCode.getCode().equals(codeDTO.code())) {
            return "제시된 코드와 다릅니다";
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

    public PresignedURLDTO uploadAbsentProveDocument(Long absentId, AbsentDocumentRequestDTO request) {
        Attendence attendence = attendenceRepository.findByIdAndDeleteAtIsNull(absentId);

        if (attendence == null) {
            throw new AttendenceNotFoundException();
        }

        String key = createObjectKey(attendence.getId(), request.fileName());
        URL presignedURL = generatePutPresignedURL(key, request.contentType());

        attendence.setEvidenceKey(key);
        attendenceRepository.save(attendence);

        return new PresignedURLDTO(presignedURL.toString());
    }

    public PresignedURLDTO getAbsentProveDocument(Long absentId) {
        Attendence attendence = attendenceRepository.findByIdAndDeleteAtIsNull(absentId);

        if (attendence == null) {
            throw new AttendenceNotFoundException();
        }

        if (attendence.getEvidenceKey() == null) {
            throw new AttendenceNotFoundException();
        }

        URL presignedURL = generateGetPresignedURL(attendence.getEvidenceKey());
        return new PresignedURLDTO(presignedURL.toString());
    }

    private String createObjectKey(Long attendenceId, String fileName) {
        String extension = "";
        if (fileName != null && fileName.lastIndexOf('.') != -1) {
            extension = fileName.substring(fileName.lastIndexOf('.')).toLowerCase();
        }
        return "document/" + attendenceId + "/" + UUID.randomUUID() + extension;
    }

    private URL generatePutPresignedURL(String key, String contentType) {
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(presignedUrlDuration))
                .putObjectRequest(objectRequest)
                .build();

        return r2Presigner.presignPutObject(presignRequest).url();
    }

    private URL generateGetPresignedURL(String key) {
        GetObjectRequest objectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(presignedUrlDuration))
                .getObjectRequest(objectRequest)
                .build();

        return r2Presigner.presignGetObject(presignRequest).url();
    }

    public String uploadNotAttendenceReason(NotAttendenceRequestDTO notAttendenceRequestDTO) {
        Schedule schedule = scheduleRepository.findById(notAttendenceRequestDTO.scheduleId()).orElseThrow(ScheduleNotFoundException::new);
        Users user = usersRepository.findById(notAttendenceRequestDTO.userId()).orElseThrow(UserNotFoundException::new);

        Attendence attendence = Attendence.builder()
                .absentReason(notAttendenceRequestDTO.reason())
                .users(user)
                .schedule(schedule)
                .attendence(AttendStatus.PERMITTED_ABSENT)
                .build();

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
        if (schedule == null) {
            return;
        }

        Set<Long> respondedUserIds = new HashSet<>();
        for (Attendence attendence : attendenceRepository.findByScheduleIdAndDeleteAtIsNull(schedule.getId())) {
            respondedUserIds.add(attendence.getUsers().getId());
        }

        List<Attendence> absents = new ArrayList<>();
        for (Users user : usersRepository.findAll()) {
            if (respondedUserIds.contains(user.getId())) {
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
