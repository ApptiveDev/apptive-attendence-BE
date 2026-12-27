package apptive.attendence;

import apptive.attendence.dto.request.CodeDTO;
import apptive.attendence.entity.Roles;
import apptive.attendence.entity.Schedule;
import apptive.attendence.entity.Users;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import apptive.attendence.service.AdminAttendService;
import apptive.attendence.service.AttendService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

@SpringBootTest
@Transactional
public class CodeTest {
    @Autowired
    private AdminAttendService adminAttendService;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private AttendService attendService;

    private String userEmail;
    private Long scheduleId;

    @BeforeEach
    void setUp() {
        Users user = Users.builder()
                .name("불참자")
                .email("penalty@academy.ac.kr")
                .role(Roles.USER)
                .part("프론트엔드")
                .department("컴퓨터공학과")
                .build();

        usersRepository.save(user);
        userEmail = user.getEmail();

        Schedule schedule = Schedule.builder()
                .title("기존 일정")
                .scheduleDate(LocalDate.parse("2025-06-24"))
                .startTime(LocalTime.parse("18:00"))
                .endTime(LocalTime.parse("19:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        scheduleRepository.save(schedule);
        scheduleId = schedule.getId();
    }

    @Test
    public void test() {
        String code = adminAttendService.createCode(scheduleId);
        System.out.println(code);
        Assertions.assertNotNull(code);
    }

    @Test
    public void test2() {
        String code = adminAttendService.createCode(scheduleId);

        CodeDTO codeDTO = new CodeDTO(code);

        String res = attendService.checkCode(codeDTO, scheduleId, userEmail);

        Assertions.assertNotNull(res);
        Assertions.assertEquals("출석에 성공하였습니다", res);
    }

    @Test
    public void test3() {
        String code = adminAttendService.createCode(scheduleId);

        CodeDTO codeDTO = new CodeDTO("1111");

        String res = attendService.checkCode(codeDTO, scheduleId, userEmail);

        Assertions.assertNotNull(res);
        Assertions.assertEquals("제시된 코드와 다릅니다", res);
    }
}
