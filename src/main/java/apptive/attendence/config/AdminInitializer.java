package apptive.attendence.config;

import apptive.attendence.entity.Roles;
import apptive.attendence.entity.Users;
import apptive.attendence.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements ApplicationRunner {

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (usersRepository.existsByRole(Roles.ADMIN)) {
            return;
        }

        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warn("관리자 계정이 없습니다. ADMIN_EMAIL과 ADMIN_PASSWORD를 설정해주세요.");
            return;
        }

        if (usersRepository.findByEmail(adminEmail).isPresent()) {
            log.error("ADMIN_EMAIL과 같은 이메일의 회원이 이미 있어 관리자 계정을 생성하지 않았습니다.");
            return;
        }

        Users admin = Users.builder()
                .name("관리자")
                .email(adminEmail)
                .password(passwordEncoder.encode(adminPassword))
                .role(Roles.ADMIN)
                .build();
        usersRepository.save(admin);
        log.info("최초 관리자 계정을 생성했습니다.");
    }
}
