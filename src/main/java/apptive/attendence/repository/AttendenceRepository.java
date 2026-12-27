package apptive.attendence.repository;

import apptive.attendence.entity.Attendence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface AttendenceRepository extends JpaRepository<Attendence, Integer> {
    public Attendence findByIdAndDeleteAtIsNull(Long id);
    public Attendence findByUsersIdAndScheduleIdAndDeleteAtIsNull(Long usersId, Long scheduleId);
    public List<Attendence> findByScheduleIdAndDeleteAtIsNull(Long scheduleId);
    public List<Attendence> findByScheduleId(Long scheduleId);
    public List<Attendence> findByUsersIdAndDeleteAtIsNull(Long userId);
    public long countByUsersIdAndDeleteAtIsNull(Long usersId);
    public Attendence findById(Long id);

    @Query("select a.evidenceKey from Attendence a where a.deleteAt is null and a.evidenceKey is not null")
    public List<String> findEvidenceKeysToReset();

    @Query("select distinct a from Attendence a join Penalty p on a.users = p.user and a.schedule = p.schedule where a.deleteAt is null")
    public List<Attendence> findWithPenalty();

    @Modifying(clearAutomatically = true)
    @Query("update Attendence a set a.deleteAt = current timestamp where a.deleteAt is null")
    public int updateDeleteAt();
}
