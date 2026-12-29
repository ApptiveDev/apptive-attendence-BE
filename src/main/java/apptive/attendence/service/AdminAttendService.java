package apptive.attendence.service;

import apptive.attendence.dto.request.UpdateAttendenceDTO;
import apptive.attendence.dto.response.AdminUpdateAttendenceResponseDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.service.UpdateAttendDTO;
import apptive.attendence.entity.Attendence;
import apptive.attendence.entity.Code;
import apptive.attendence.entity.Penalty;
import apptive.attendence.entity.Schedule;
import apptive.attendence.entity.Users;
import apptive.attendence.exception.AttendenceNotFoundException;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.CodeRepository;
import apptive.attendence.repository.PenaltyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAttendService {

    private final CodeRepository codeRepository;
    private final AttendenceRepository attendenceRepository;
    private final PenaltyRepository penaltyRepository;
    private final TransactionTemplate transactionTemplate;

    private final R2Service r2Service;
    private final S3Client r2Client;

    @Value("${R2_BUCKET_NAME}")
    private String bucketName;

    private final Integer duration = 60*10;

    public String createCode(Long scheduleId) {
        String uuid = UUID.randomUUID().toString().replaceAll("[^0-9]", "");
        String uuidCode = uuid.substring(0,4);

        Code code = Code.builder()
                .code(uuidCode)
                .scheduleId(scheduleId)
                .duration(duration)
                        .build();
        codeRepository.save(code);
        return uuidCode;
    }

    @Transactional
    public AdminUpdateAttendenceResponseDTO updateAttendence(Long attendenceId, UpdateAttendenceDTO attendenceDTO) {
        Attendence attendence = attendenceRepository.findById(attendenceId).orElseThrow(AttendenceNotFoundException::new);
        String evidenceKey = null;
        String presignedURL = null;

        if (attendenceDTO.document() != null) {
            evidenceKey = r2Service.createObjectKey(attendenceId, attendenceDTO.document().fileName());
            presignedURL = r2Service.generatePutPresignedURL(evidenceKey, attendenceDTO.document().contentType()).toString();
        }

        UpdateAttendDTO updateAttendDTO = new UpdateAttendDTO(
                attendenceDTO.attend(),
                attendenceDTO.reason(),
                evidenceKey
        );

        attendence.updateAttendence(updateAttendDTO);
        attendenceRepository.save(attendence);

        Users user = attendence.getUsers();
        Schedule schedule = attendence.getSchedule();
        Integer penalty = 0;

        Penalty assignedPenalty = penaltyRepository.findByUserIdAndScheduleId(user.getId(), schedule.getId());
        if (assignedPenalty != null) {
            penalty = assignedPenalty.getPenaltyRule().getPenalty();
        }

        AttendenceResponseDTO attendenceResponseDTO = new AttendenceResponseDTO(
                user.getId(),
                user.getName(),
                schedule.getScheduleDate(),
                schedule.getTitle(),
                attendence.getAttendence(),
                attendence.getAbsentReason(),
                penalty
        );

        return new AdminUpdateAttendenceResponseDTO(attendenceResponseDTO, presignedURL);
    }

    public String resetAttendence() {
        List<String> getEvidenceKeys = transactionTemplate.execute(status -> {
            List<String> evidenceKeys = attendenceRepository.findEvidenceKeysToReset();
            attendenceRepository.updateDeleteAt();
            penaltyRepository.deleteAllInBatch();

            return evidenceKeys;
        });

        if (getEvidenceKeys.isEmpty()) {
            return "초기화 성공";
        }

        List<ObjectIdentifier> keys = getEvidenceKeys.stream()
                        .map(key -> ObjectIdentifier.builder()
                                .key(key)
                                .build())
                        .collect(Collectors.toList());

        r2Client.deleteObjects(DeleteObjectsRequest.builder()
                .bucket(bucketName)
                .delete(Delete.builder()
                        .objects(keys)
                        .build())
                .build());

        return "초기화 성공";
    }
}
