package apptive.attendence.controller;

import apptive.attendence.dto.response.ScheduleInfoDTO;
import apptive.attendence.dto.response.ScheduleResponseDTO;
import apptive.attendence.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ScheduleController {
    private final ScheduleService scheduleService;

    @GetMapping("/schedules")
    public ResponseEntity<List<ScheduleInfoDTO>> getAllSchedules() {
        List<ScheduleInfoDTO> allSchedules = scheduleService.getAllSchedulesInfo();
        return ResponseEntity.ok(allSchedules);
    }

    @GetMapping("/schedule/{scheduleId}")
    public ResponseEntity<ScheduleResponseDTO> getScheduleById(@PathVariable long scheduleId) {
        ScheduleResponseDTO schedule = scheduleService.getScheduleById(scheduleId);
        return ResponseEntity.ok(schedule);
    }
}
