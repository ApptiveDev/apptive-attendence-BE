package apptive.attendence;

import apptive.attendence.dto.request.AbsentDocumentRequestDTO;
import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.PresignedURLDTO;
import apptive.attendence.entity.AttendStatus;
import apptive.attendence.entity.Attendence;
import apptive.attendence.entity.Roles;
import apptive.attendence.entity.Schedule;
import apptive.attendence.entity.Users;
import apptive.attendence.exception.AttendenceNotFoundException;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import apptive.attendence.service.AttendService;
import apptive.attendence.service.UserService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@SpringBootTest
@Transactional
public class AttendTest {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private AttendenceRepository attendenceRepository;

    @Autowired
    private AttendService attendService;

    private long userId;
    private String userEmail;
    private String otherEmail;
    private String adminEmail;
    private long scheduleId;
    private long documentRequestId;

    @BeforeEach
    public void setUpBeforeClass() throws Exception {
        Users user = Users.builder()
                .name("불참자")
                .email("penalty@academy.ac.kr")
                .role(Roles.USER)
                .part("프론트엔드")
                .department("컴퓨터공학과")
                .build();

        usersRepository.save(user);
        userId = user.getId();
        userEmail = user.getEmail();

        Users other = Users.builder()
                .name("다른부원")
                .email("other@academy.ac.kr")
                .role(Roles.USER)
                .part("백엔드")
                .department("컴퓨터공학과")
                .build();

        Users admin = Users.builder()
                .name("관리자")
                .email("attend-admin@academy.ac.kr")
                .role(Roles.ADMIN)
                .part("백엔드")
                .department("컴퓨터공학과")
                .build();

        usersRepository.save(other);
        usersRepository.save(admin);
        otherEmail = other.getEmail();
        adminEmail = admin.getEmail();

        Schedule schedule = Schedule.builder()
                .title("기존 일정")
                .scheduleDate(LocalDate.parse("2025-06-24"))
                .startTime(LocalTime.parse("18:00"))
                .endTime(LocalTime.parse("19:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        Schedule schedule2 = Schedule.builder()
                .title("기존 일정2")
                .scheduleDate(LocalDate.parse("2025-06-25"))
                .startTime(LocalTime.parse("18:00"))
                .endTime(LocalTime.parse("19:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        Schedule schedule3 = Schedule.builder()
                .title("또다른일정")
                .scheduleDate(LocalDate.parse("2025-06-25"))
                .startTime(LocalTime.parse("16:00"))
                .endTime(LocalTime.parse("17:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        scheduleRepository.save(schedule);
        scheduleRepository.save(schedule2);
        scheduleRepository.save(schedule3);
        scheduleId = schedule2.getId();

        attendenceRepository.save(Attendence.builder()
                .users(user)
                .schedule(schedule)
                .attendence(AttendStatus.PRESENT)
                .build());

        attendenceRepository.save(Attendence.builder()
                .users(user)
                .schedule(schedule2)
                .attendence(AttendStatus.NON_PERMITTED_ABSENT)
                .build());

        Attendence attendence3 = Attendence.builder()
                .users(user)
                .schedule(schedule3)
                .attendence(AttendStatus.PERMITTED_ABSENT)
                .absentReason("병원")
                .build();

        attendenceRepository.save(attendence3);
        documentRequestId = attendence3.getId();
    }

    @Test
    public void updateNotAttend() {
        NotAttendenceRequestDTO notAttend = new NotAttendenceRequestDTO(
                scheduleId,
                "개인 사유"
        );

        String res = attendService.uploadNotAttendenceReason(notAttend, userEmail);

        Assertions.assertEquals("사유 제출 확인", res);
    }

    @Test
    public void attendList() {
        List<AttendenceResponseDTO> responses = attendService.AttendenceList(userEmail);

        Assertions.assertNotNull(responses);
        Assertions.assertEquals(3, responses.size());
    }

    @Test
    public void uploadNotAttendFile() {
        AbsentDocumentRequestDTO request = new AbsentDocumentRequestDTO("test.pdf", "application/pdf");
        PresignedURLDTO presignedURLDTO = attendService.uploadAbsentProveDocument(documentRequestId, request, userEmail);

        Assertions.assertNotNull(presignedURLDTO);
        System.out.println(presignedURLDTO.presignedURL());
    }

    @Test
    public void uploadOtherUserFile() {
        AbsentDocumentRequestDTO request = new AbsentDocumentRequestDTO("test.pdf", "application/pdf");

        Assertions.assertThrows(AttendenceNotFoundException.class,
                () -> attendService.uploadAbsentProveDocument(documentRequestId, request, otherEmail));
        Assertions.assertThrows(AttendenceNotFoundException.class,
                () -> attendService.uploadAbsentProveDocument(documentRequestId, request, adminEmail));
    }

    @Test
    public void getAbsentFile() {
        AbsentDocumentRequestDTO request = new AbsentDocumentRequestDTO("test.pdf", "application/pdf");
        attendService.uploadAbsentProveDocument(documentRequestId, request, userEmail);

        Assertions.assertNotNull(attendService.getAbsentProveDocument(documentRequestId, userEmail));
        Assertions.assertNotNull(attendService.getAbsentProveDocument(documentRequestId, adminEmail));
        Assertions.assertThrows(AttendenceNotFoundException.class,
                () -> attendService.getAbsentProveDocument(documentRequestId, otherEmail));
    }
}
