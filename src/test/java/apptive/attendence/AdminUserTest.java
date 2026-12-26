package apptive.attendence;

import apptive.attendence.dto.request.UpdateAttendenceDTO;
import apptive.attendence.dto.response.AdminUpdateAttendenceResponseDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.UserResponseDTO;
import apptive.attendence.entity.*;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import apptive.attendence.service.AdminAttendService;
import apptive.attendence.service.AdminUserService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@SpringBootTest
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class AdminUserTest {
    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private AdminUserService adminUserService;
    @Autowired
    private ScheduleRepository scheduleRepository;

    private long user1Id;
    private long user2Id;

    private long schedule1Id;

    private long attendence1Id;
    private long attendence2Id;
    @Autowired
    private AttendenceRepository attendenceRepository;
    @Autowired
    private AdminAttendService adminAttendService;

    @BeforeAll
    public void setUp() {
        Users admin = Users.builder()
                .name("관리자")
                .email("admin1@academy.ac.kr")
                .part("백엔드")
                .department("컴퓨터공학과")
                .generation(58)
                .role(Roles.ADMIN)
                .build();
        usersRepository.save(admin);

        Users user1 = Users.builder()
                .name("유저")
                .email("user1@academy.ac.kr")
                .part("기획")
                .department("경영학과")
                .generation(58)
                .role(Roles.USER)
                .build();

        Users user2 = Users.builder()
                .name("유저2")
                .email("user2@academy.ac.kr")
                .part("디자이너")
                .department("디자인과")
                .generation(58)
                .role(Roles.USER)
                .build();

        usersRepository.save(user1);
        usersRepository.save(user2);

        user1Id = user1.getId();
        user2Id = user2.getId();

        Schedule schedule1 = Schedule.builder()
                .title("기존 일정")
                .scheduleDate(LocalDate.parse("2025-06-24"))
                .startTime(LocalTime.parse("18:00"))
                .endTime(LocalTime.parse("19:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        scheduleRepository.save(schedule1);

        schedule1Id = schedule1.getId();

        Attendence attendence1 = Attendence.builder()
                .users(user1)
                .schedule(schedule1)
                .attendence(AttendStatus.PRESENT)
                .build();

        Attendence attendence2 = Attendence.builder()
                .users(user2)
                .schedule(schedule1)
                .attendence(AttendStatus.NON_PERMITTED_ABSENT)
                .build();

        attendenceRepository.save(attendence1);
        attendenceRepository.save(attendence2);

        attendence1Id = attendence1.getId();
        attendence2Id = attendence2.getId();
    }

    @AfterAll
    public void tearDown() {
        attendenceRepository.deleteAll();
        scheduleRepository.deleteAll();
        usersRepository.deleteAll();
    }

    @Test
    public void allUsersGetTest() {
        List<UserResponseDTO> allUsers = adminUserService.getAllUsers();
        Assertions.assertEquals(3, allUsers.size());
    }

    @Test
    public void allAttendenceGetTest() {
        List<AttendenceResponseDTO> allAttends = adminUserService.getAllAttendences(user1Id);

        Assertions.assertEquals(1, allAttends.size());

        AttendenceResponseDTO attendence = allAttends.get(0);

        Assertions.assertEquals(AttendStatus.PRESENT, attendence.attend());
    }

    @Test
    public void updateAttendenceTest() {
        UpdateAttendenceDTO newAttendence = new UpdateAttendenceDTO(
                AttendStatus.PERMITTED_ABSENT,
                "개인 사정으로 불참",
                null
        );

        AdminUpdateAttendenceResponseDTO responseDTO = adminAttendService.updateAttendence(attendence2Id, newAttendence);
        Assertions.assertEquals(AttendStatus.PERMITTED_ABSENT, responseDTO.attendence().attend());
        Assertions.assertEquals("개인 사정으로 불참", responseDTO.attendence().reason());
        Assertions.assertNull(responseDTO.presignedURL());

    }
}
