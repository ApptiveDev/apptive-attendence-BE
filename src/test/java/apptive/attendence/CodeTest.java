package apptive.attendence;

import apptive.attendence.dto.request.CodeDTO;
import apptive.attendence.repository.AttendenceRepository;
import apptive.attendence.service.AdminAttendService;
import apptive.attendence.service.AttendService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
public class CodeTest {
    @Autowired
    private AdminAttendService adminAttendService;

    @Autowired
    private AttendService attendService;

    @Test
    public void test() {
        String code = adminAttendService.createCode();
        System.out.println(code);
        Assertions.assertNotNull(code);
    }

    @Test
    public void test2() {
        String code = adminAttendService.createCode();

        CodeDTO codeDTO = new CodeDTO(code);

        String res = attendService.checkCode(codeDTO);

        Assertions.assertNotNull(res);
        Assertions.assertEquals("출석에 성공하였습니다", res);
    }

    @Test
    public void test3() {
        String code = adminAttendService.createCode();

        CodeDTO codeDTO = new CodeDTO("1111");

        String res = attendService.checkCode(codeDTO);

        Assertions.assertNotNull(res);
        Assertions.assertEquals("제시된 코드와 다릅니다", res);
    }
}
