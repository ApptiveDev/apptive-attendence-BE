package apptive.attendence;

import apptive.attendence.dto.request.ScheduleRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.ScheduleResponseDTO;
import apptive.attendence.entity.AttendStatus;
import apptive.attendence.entity.Schedule;
import apptive.attendence.entity.Users;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import apptive.attendence.scheduler.CheckAttendenceScheduler;
import apptive.attendence.service.AdminScheduleService;
import apptive.attendence.service.AttendService;
import apptive.attendence.service.ScheduleService;
import org.hibernate.annotations.Check;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest
public class AutoAttendenceTest {

    @Autowired
    private AdminScheduleService adminScheduleService;

    @Autowired
    private AttendService attendService;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private AttendenceRepository attendenceRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private CheckAttendenceScheduler scheduler;

    private Users user;
    private final List<Long> scheduleIds = new ArrayList<>();

    @BeforeAll
    public void setUp() {
        user = Users.builder()
                .name("암묵적불참자")
                .generation(25)
                .email("alpha@academy.ac.kr")
                .department("경영학과")
                .part("기획")
                .registrationDate(LocalDateTime.now().minusDays(1))
                .build();

        usersRepository.save(user);
    }

    @Test
    public void attendenceRegister() {
        ScheduleRequestDTO requestDTO = new ScheduleRequestDTO(
                "다음 일정",
                LocalDate.now().plusDays(1),
                LocalTime.of(15,0),
                LocalTime.of(16,0),
                5,
                10
        );

        ScheduleResponseDTO responseDTO = adminScheduleService.save(requestDTO);
        scheduleIds.add(responseDTO.scheduleId());
        Assertions.assertTrue(scheduler.isRegistered(responseDTO.scheduleId()));
    }

    @Test
    public void autoAttendenceCheck() {
        Schedule schedule = Schedule.builder()
                .title("지난 일정")
                .scheduleDate(LocalDate.now())
                .startTime(LocalTime.of(15,0))
                .endTime(LocalTime.of(16,0))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        scheduleRepository.save(schedule);
        scheduleIds.add(schedule.getId());

        attendService.checkAttendence(schedule.getId());

        List<AttendenceResponseDTO> attends = attendService.AttendenceList("alpha@academy.ac.kr");
        Assertions.assertEquals(1, attends.size());
        Assertions.assertEquals(AttendStatus.NON_PERMITTED_ABSENT, attends.get(0).attend());
    }

    @AfterAll
    public void tearDown() {
        for (Long scheduleId : scheduleIds) {
            attendenceRepository.deleteAll(attendenceRepository.findByScheduleIdAndDeleteAtIsNull(scheduleId));
            adminScheduleService.deleteSchedule(scheduleId);
        }
        usersRepository.delete(user);
    }
}
