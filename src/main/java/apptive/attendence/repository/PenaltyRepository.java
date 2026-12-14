package apptive.attendence.repository;

import apptive.attendence.entity.Penalty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PenaltyRepository extends JpaRepository<Penalty, Long> {
    public Penalty findByUserIdAndScheduleId(Long userId, Long scheduleId);
    public List<Penalty> findByUserId(Long userId);
    public void deleteById(long id);
}
