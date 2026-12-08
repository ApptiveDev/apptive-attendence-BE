package apptive.attendence.repository;

import apptive.attendence.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    public Schedule findById(long id);

    @Query("select s " +
            "from Schedule s " +
            "where s.scheduleDate <= :today " +
            "order by s.scheduleDate desc, s.endTime desc limit 1")
    public Schedule findLastSchedule(LocalDate today);
}
