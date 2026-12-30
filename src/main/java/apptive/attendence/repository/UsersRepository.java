package apptive.attendence.repository;

import apptive.attendence.entity.Roles;
import apptive.attendence.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsersRepository extends JpaRepository<Users, Long> {
    public Optional<Users> findById(long id);
    public Optional<Users> findByEmail(String email);
    public boolean existsByRole(Roles role);
}
