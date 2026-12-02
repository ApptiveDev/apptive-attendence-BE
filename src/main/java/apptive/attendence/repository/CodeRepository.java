package apptive.attendence.repository;

import apptive.attendence.entity.Code;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

public interface CodeRepository extends CrudRepository<Code, Long> {
    Code findTopByOrderByCreatedAtDesc();
}
