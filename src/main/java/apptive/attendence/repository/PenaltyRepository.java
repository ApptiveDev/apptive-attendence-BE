package apptive.attendence.repository;

import apptive.attendence.entity.Penalty;
import apptive.attendence.entity.Schedule;
import apptive.attendence.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PenaltyRepository extends JpaRepository<Penalty, Long> {
    public Penalty findByUsersAndSchedule(Users user, Schedule schedule);
    public void deleteById(long id);
}
