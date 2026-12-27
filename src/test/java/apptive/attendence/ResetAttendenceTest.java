package apptive.attendence;

import apptive.attendence.dto.request.AbsentDocumentRequestDTO;
import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.entity.AttendStatus;
import apptive.attendence.entity.Attendence;
import apptive.attendence.entity.Schedule;
import apptive.attendence.entity.Users;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import apptive.attendence.service.AdminAttendService;
import apptive.attendence.service.AttendService;
import org.aspectj.lang.annotation.Before;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest
public class ResetAttendenceTest {

    @Autowired
    private AttendenceRepository attendenceRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private AttendService attendService;

    @Autowired
    private AdminAttendService adminAttendService;

    @MockitoBean
    private S3Client r2Client;

    @BeforeAll
    public void setUp() {
        Users user = Users.builder()
                .name("신입디자이너")
                .password("123456")
                .email("beta@academy.ac.kr")
                .part("다자이너")
                .department("산업디자인과")
                .generation(26)
                .build();

        Users user2 = Users.builder()
                .name("신입백엔드")
                .password("789789")
                .email("delta@academy.ac.kr")
                .part("백엔드")
                .department("컴퓨터공학과")
                .generation(26)
                .build();

        usersRepository.save(user);
        usersRepository.save(user2);

        Schedule schedule = Schedule.builder()
                .title("신입 OT")
                .scheduleDate(LocalDate.of(2027,3,20))
                .startTime(LocalTime.of(16,0))
                .endTime(LocalTime.of(18,0))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        scheduleRepository.save(schedule);

        Attendence attendence = Attendence.builder()
                .users(user)
                .schedule(schedule)
                .attendence(AttendStatus.PRESENT)
                .build();

        Attendence attendence2 = Attendence.builder()
                .users(user2)
                .attendence(AttendStatus.PERMITTED_ABSENT)
                .absentReason("질병 결석")
                .build();

        attendenceRepository.save(attendence);
        attendenceRepository.save(attendence2);

        AbsentDocumentRequestDTO requestDTO = new AbsentDocumentRequestDTO("파일이름.jpg", "image/jpeg");
        attendService.uploadAbsentProveDocument(attendence2.getId(), requestDTO, user2.getEmail());
    }

    @Test
    public void resetTest() {
        String result = adminAttendService.resetAttendence();
        List<Attendence> attendenceList = attendenceRepository.findAll();
        List<Attendence> leftAttend = attendenceList.stream()
                        .filter(a -> a.getDeleteAt() == null)
                        .collect(Collectors.toList());

        Assertions.assertEquals("초기화 성공", result);
        Assertions.assertEquals(0, leftAttend.size());
        verify(r2Client, times(1)).deleteObjects(any(DeleteObjectsRequest.class));
    }

    @AfterAll
    public void cleanUp() {
        attendenceRepository.deleteAll();
        scheduleRepository.deleteAll();
        usersRepository.deleteAll();
    }
}
