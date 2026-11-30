package apptive.attendence.service;

import apptive.attendence.dto.response.ScheduleInfoDTO;
import apptive.attendence.dto.response.ScheduleResponseDTO;
import apptive.attendence.entity.Schedule;
import apptive.attendence.exception.ScheduleNotFoundException;
import apptive.attendence.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleService {
    private final ScheduleRepository scheduleRepository;

    public List<ScheduleInfoDTO> getAllSchedulesInfo() {
        List<Schedule> schedules = scheduleRepository.findAll();
        List<ScheduleInfoDTO> scheduleInfoDTOs = new ArrayList<>();

        for (Schedule schedule : schedules) {
            scheduleInfoDTOs.add(ScheduleInfoDTO.fromSchedule(schedule));
        }

        return scheduleInfoDTOs;
    }

    public ScheduleResponseDTO getScheduleById(Long id) {
        Schedule schedule = scheduleRepository.findById(id).orElse(null);
        if (schedule == null) {
            throw new ScheduleNotFoundException();
        }

        return ScheduleResponseDTO.from(schedule);
    }
}
