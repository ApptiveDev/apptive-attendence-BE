package apptive.attendence.scheduler;

import apptive.attendence.entity.Schedule;
import apptive.attendence.repository.ScheduleRepository;
import apptive.attendence.service.AttendService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Service
@RequiredArgsConstructor
public class CheckAttendenceScheduler {

    private final ScheduleRepository scheduleRepository;
    private final AttendService attendService;
    private final TaskScheduler taskScheduler;

    private final Map<Long, ScheduledFuture<?>> tasks = new ConcurrentHashMap<>();
    private final Long delayMinutes = 10L;

    @EventListener(ApplicationReadyEvent.class)
    public void registerAll() {
        for (Schedule schedule : scheduleRepository.findAll()) {
            register(schedule);
        }
    }

    public void register(Schedule schedule) {
        cancel(schedule.getId());

        if (schedule.getScheduleDate() == null || schedule.getEndTime() == null) {
            return;
        }

        Long scheduleId = schedule.getId();
        LocalDateTime runAt = LocalDateTime.of(schedule.getScheduleDate(), schedule.getEndTime()).plusMinutes(delayMinutes);

        ScheduledFuture<?> task = taskScheduler.schedule(
                () -> {
                    tasks.remove(scheduleId);
                    attendService.checkAttendence(scheduleId);
                },
                runAt.atZone(ZoneId.systemDefault()).toInstant()
        );
        tasks.put(scheduleId, task);
    }

    public void cancel(Long scheduleId) {
        ScheduledFuture<?> task = tasks.remove(scheduleId);
        if (task != null) {
            task.cancel(false);
        }
    }

    public boolean isRegistered(Long scheduleId) {
        ScheduledFuture<?> task = tasks.get(scheduleId);
        return task != null && !task.isDone();
    }
}
