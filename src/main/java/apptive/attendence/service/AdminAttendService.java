package apptive.attendence.service;

import apptive.attendence.entity.Code;
import apptive.attendence.repository.CodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAttendService {

    private final CodeRepository codeRepository;
    private final Integer duration = 60*10;

    public String createCode() {
        String uuid = UUID.randomUUID().toString().replaceAll("[^0-9]", "");
        String uuidCode = uuid.substring(0,4);

        Code code = Code.builder()
                .code(uuidCode)
                .duration(duration)
                        .build();
        codeRepository.save(code);
        return uuidCode;
    }
}
