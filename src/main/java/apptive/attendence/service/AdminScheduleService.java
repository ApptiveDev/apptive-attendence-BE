package apptive.attendence.service;

import apptive.attendence.dto.request.ScheduleRequestDTO;
import apptive.attendence.dto.response.ScheduleResponseDTO;
import apptive.attendence.dto.response.SimpleUserDTO;
import apptive.attendence.dto.response.TotalUserDTO;
import apptive.attendence.entity.AttendStatus;
import apptive.attendence.entity.Attendence;
import apptive.attendence.entity.Schedule;
import apptive.attendence.entity.Users;
import apptive.attendence.exception.ScheduleNotFoundException;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.repository.UsersRepository;
import apptive.attendence.scheduler.CheckAttendenceScheduler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class AdminScheduleService {

    private final UsersRepository usersRepository;
    private final ScheduleRepository scheduleRepository;
    private final AttendenceRepository attendenceRepository;
    private final CheckAttendenceScheduler checkAttendenceScheduler;

    @Transactional
    public ScheduleResponseDTO save(ScheduleRequestDTO scheduleRequestDTO) {
        Schedule schedule = Schedule.builder()
                        .title(scheduleRequestDTO.title())
                        .scheduleDate(scheduleRequestDTO.scheduleDate())
                        .startTime(scheduleRequestDTO.startTime())
                        .endTime(scheduleRequestDTO.endTime())
                        .permissionPenalty(scheduleRequestDTO.permissionPenalty())
                        .nonPermissionPenalty(scheduleRequestDTO.nonPermissionPenalty())
                        .build();
        scheduleRepository.save(schedule);
        checkAttendenceScheduler.register(schedule);
        return ScheduleResponseDTO.from(schedule);
    }

    @Transactional
    public ScheduleResponseDTO update(ScheduleRequestDTO scheduleRequestDTO, Long id) {
        Schedule oldSchedule = scheduleRepository.findById(id).orElseThrow(ScheduleNotFoundException::new);

        oldSchedule.updateScheduleInfo(scheduleRequestDTO);
        scheduleRepository.save(oldSchedule);
        checkAttendenceScheduler.register(oldSchedule);
        return ScheduleResponseDTO.from(oldSchedule);
    }

    @Transactional
    public void deleteSchedule(Long id) {
        scheduleRepository.deleteById(id);
        checkAttendenceScheduler.cancel(id);
    }

    @Transactional(readOnly = true)
    public TotalUserDTO getTotalAttendence(Long scheduleId) {
        List<Users> users = usersRepository.findAll();

        Set<Long> presentUserIds = new HashSet<>();
        for (Attendence attendence : attendenceRepository.findByScheduleIdAndDeleteAtIsNull(scheduleId)) {
            if (attendence.getAttendence() == AttendStatus.PRESENT) {
                presentUserIds.add(attendence.getUsers().getId());
            }
        }

        List<SimpleUserDTO> attendees = new ArrayList<>();
        List<SimpleUserDTO> nonAttendees = new ArrayList<>();

        for (Users user : users) {
            Long userId = user.getId();

            SimpleUserDTO simpleUserDTO = new SimpleUserDTO(
                    userId, user.getName()
            );

            if (presentUserIds.contains(userId)) {
                attendees.add(simpleUserDTO);
            } else {
                nonAttendees.add(simpleUserDTO);
            }
        }

        TotalUserDTO totalUserDTO = new TotalUserDTO(
                attendees, nonAttendees
        );
        return totalUserDTO;
    }
}
