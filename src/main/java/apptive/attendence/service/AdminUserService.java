package apptive.attendence.service;

import apptive.attendence.dto.request.PenaltyRequestDTO;
import apptive.attendence.dto.request.RoleRequestDTO;
import apptive.attendence.dto.request.SignupRequestDTO;
import apptive.attendence.dto.request.UserRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.PenaltyDTO;
import apptive.attendence.dto.response.PenaltyResponseDTO;
import apptive.attendence.dto.response.UserResponseDTO;
import apptive.attendence.entity.*;
import apptive.attendence.exception.PenaltyNotFoundException;
import apptive.attendence.exception.PenaltyRuleNotFoundException;
import apptive.attendence.exception.ScheduleNotFoundException;
import apptive.attendence.exception.UserNotFoundException;
import apptive.attendence.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminUserService {

    private final UsersRepository usersRepository;
    private final PenaltyRepository penaltyRepository;
    private final ScheduleRepository scheduleRepository;
    private final PenaltyRuleRepository ruleRepository;
    private final AttendenceRepository attendenceRepository;
    private final S3Client r2Client;

    @Value("${R2_BUCKET_NAME}")
    private String bucketName;

    private record AttendenceKey(Long userId, Long scheduleId) {}

    @Transactional(readOnly = true)
    public List<UserResponseDTO> getAllUsers() {
        List<Users> users = usersRepository.findAll();
        List<UserResponseDTO> userResponseDTOs = new ArrayList<>();
        for (Users user : users) {
            userResponseDTOs.add(UserResponseDTO.from(user));
        }
        return userResponseDTOs;
    }

    @Transactional(readOnly = true)
    public List<PenaltyResponseDTO> getAllPenalties() {
        List<Penalty> allPenalties = penaltyRepository.findAll();
        Map<AttendenceKey, List<Penalty>> penalties = new HashMap<>();
        List<PenaltyResponseDTO> penaltiesResponseDTOs = new ArrayList<>();

        Map<AttendenceKey, String> absentReasons = new HashMap<>();
        for (Attendence attendence : attendenceRepository.findWithPenalty()) {
            AttendenceKey attendenceKey = new AttendenceKey(attendence.getUsers().getId(), attendence.getSchedule().getId());
            absentReasons.put(attendenceKey, attendence.getAbsentReason());
        }

        for (Penalty penalty : allPenalties) {
            AttendenceKey key = new AttendenceKey(penalty.getUser().getId(), penalty.getSchedule().getId());

            if (!penalties.containsKey(key)) {
                penalties.put(key, new ArrayList<>());
            }
            penalties.get(key).add(penalty);
        }

        for (AttendenceKey key : penalties.keySet()) {
            List<Penalty> groupedPenalties = penalties.get(key);
            String absentReason = absentReasons.get(key);

            List<PenaltyDTO> penaltyDTOs = new ArrayList<>();
            for (Penalty penalty : groupedPenalties) {
                penaltyDTOs.add(new PenaltyDTO(penalty.getId(), penalty.getPenaltyRule().getPenalty(), absentReason, penalty.getPenaltyRule().getNotes()));
            }

            Integer total = penaltyDTOs.stream()
                    .mapToInt(PenaltyDTO::penalty)
                    .sum();

            Penalty first = groupedPenalties.get(0);
            PenaltyResponseDTO responseDTO = new PenaltyResponseDTO(
                    first.getSchedule().getScheduleDate(),
                    first.getUser().getName(),
                    penaltyDTOs,
                    total
            );
            penaltiesResponseDTOs.add(responseDTO);
        }
        return penaltiesResponseDTOs;
    }

    @Transactional(readOnly = true)
    public List<AttendenceResponseDTO> getAllAttendences(Long userId) {
        Users user = usersRepository.findById(userId).orElseThrow(UserNotFoundException::new);

        List<Attendence> attendences = attendenceRepository.findByUsersIdAndDeleteAtIsNull(userId);

        Map<Long, Integer> penaltyBySchedule = new HashMap<>();
        for (Penalty assignedPenalty : penaltyRepository.findByUserId(userId)) {
            Long scheduleId = assignedPenalty.getSchedule().getId();
            Integer penalty = assignedPenalty.getPenaltyRule().getPenalty();
            penaltyBySchedule.put(scheduleId, penaltyBySchedule.getOrDefault(scheduleId, 0) + penalty);
        }

        List<AttendenceResponseDTO> attendenceResponseDTOs = new ArrayList<>();

        for (Attendence attendence : attendences) {
            Schedule schedule = attendence.getSchedule();
            Integer penalty = penaltyBySchedule.getOrDefault(schedule.getId(), 0);

            attendenceResponseDTOs.add(
                    new AttendenceResponseDTO(
                            userId, user.getName(), schedule.getScheduleDate(), schedule.getTitle(),
                            attendence.getAttendence(), attendence.getAbsentReason(), penalty
                    )
            );
        }
        return attendenceResponseDTOs;
    }

    @Transactional
    public PenaltyRequestDTO addPenalty(PenaltyRequestDTO penaltyRequestDTO) {

        Users user = usersRepository.findById(penaltyRequestDTO.userId()).orElse(null);

        if (user == null) {
            throw new UserNotFoundException();
        }

        Schedule schedule = scheduleRepository.findById(penaltyRequestDTO.scheduleId()).orElse(null);

        if (schedule == null) {
            throw new ScheduleNotFoundException();
        }

        PenaltyRule rule = ruleRepository.findById(penaltyRequestDTO.penaltyRuleId()).orElse(null);

        if (rule == null) {
            throw new PenaltyRuleNotFoundException();
        }

        Penalty penalty = Penalty.builder()
                .user(user)
                .penaltyDate(LocalDate.now())
                .schedule(schedule)
                .penaltyRule(rule)
                .build();

        penaltyRepository.save(penalty);
        return penaltyRequestDTO;
    }

    @Transactional
    public UserResponseDTO addUser(SignupRequestDTO signupRequestDTO) {
        Users user = Users.builder()
                .name(signupRequestDTO.name())
                .email(signupRequestDTO.email())
                .part(signupRequestDTO.part())
                .generation(signupRequestDTO.generation())
                .studentId(signupRequestDTO.studentId())
                .department(signupRequestDTO.department())
                .build();

        usersRepository.save(user);
        return UserResponseDTO.from(user);
    }

    @Transactional
    public UserResponseDTO updateRole(Long userId, RoleRequestDTO roleRequestDTO) {
        if (roleRequestDTO.role() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "변경할 권한을 입력해주세요.");
        }

        Users user = usersRepository.findById(userId).orElse(null);

        if (user == null) {
            throw new UserNotFoundException();
        }

        user.updateRole(roleRequestDTO.role());
        return UserResponseDTO.from(user);
    }

    @Transactional
    public void deletePenalty(long penaltyId) {
        penaltyRepository.deleteById(penaltyId);
    }

    @Transactional
    public void deleteUser(long userId) {
        Users user = usersRepository.findById(userId).orElseThrow(UserNotFoundException::new);

        List<ObjectIdentifier> keys = new ArrayList<>();
        for (Attendence attendence : user.getAttendences()) {
            if (attendence.getEvidenceKey() != null) {
                keys.add(ObjectIdentifier.builder()
                        .key(attendence.getEvidenceKey())
                        .build());
            }
        }

        usersRepository.delete(user);

        if (keys.isEmpty()) {
            return;
        }

        r2Client.deleteObjects(DeleteObjectsRequest.builder()
                .bucket(bucketName)
                .delete(Delete.builder()
                        .objects(keys)
                        .build())
                .build());
    }
}
