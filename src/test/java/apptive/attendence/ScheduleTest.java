package apptive.attendence;

import apptive.attendence.dto.response.ScheduleInfoDTO;
import apptive.attendence.dto.response.ScheduleResponseDTO;
import apptive.attendence.entity.Schedule;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.service.ScheduleService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class ScheduleTest {
    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private ScheduleService scheduleService;

    long id1;
    long id2;
    long id3;

    @BeforeAll
    public void setUpBeforeClass() throws Exception {
        Schedule schedule1 = Schedule.builder()
                .title("일정1")
                .scheduleDate(LocalDate.parse("2026-11-30"))
                .startTime(LocalTime.parse("18:00"))
                .endTime(LocalTime.parse("19:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        Schedule schedule2 = Schedule.builder()
                .title("일정2")
                .scheduleDate(LocalDate.parse("2026-12-01"))
                .startTime(LocalTime.parse("18:00"))
                .endTime(LocalTime.parse("19:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        Schedule schedule3 = Schedule.builder()
                .title("일정3")
                .scheduleDate(LocalDate.parse("2026-12-02"))
                .startTime(LocalTime.parse("18:00"))
                .endTime(LocalTime.parse("19:00"))
                .permissionPenalty(5)
                .nonPermissionPenalty(10)
                .build();

        Schedule saved1 = scheduleRepository.save(schedule1);
        Schedule saved2 = scheduleRepository.save(schedule2);
        Schedule saved3 = scheduleRepository.save(schedule3);

        id1 = saved1.getId();
        id2 = saved2.getId();
        id3 = saved3.getId();
    }

    @Test
    public void testFindById() {
        ScheduleResponseDTO result = scheduleService.getScheduleById(id1);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(id1, result.scheduleId());
        Assertions.assertEquals(LocalDate.parse("2026-11-30"), result.scheduleDate());
    }

    @Test
    public void testFindAll() {
        List<ScheduleInfoDTO> allSchedules = scheduleService.getAllSchedulesInfo();

        Assertions.assertNotNull(allSchedules);
        Assertions.assertEquals(3, allSchedules.size());
    }
}
