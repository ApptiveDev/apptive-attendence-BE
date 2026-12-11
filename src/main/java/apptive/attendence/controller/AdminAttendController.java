package apptive.attendence.controller;

import apptive.attendence.dto.request.UpdateAttendenceDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.service.AdminAttendService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
 @RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAttendController {

    private final AdminAttendService adminAttendService;

    @GetMapping("/create-code")
    public ResponseEntity<String> createCode() {
        String code = adminAttendService.createCode();
        return ResponseEntity.ok(code);
    }

    @PatchMapping("/{attendId}")
    public ResponseEntity<AttendenceResponseDTO> updateAttendence(@PathVariable("attendId") Long attendId,
                                                                  @RequestBody UpdateAttendenceDTO updateAttendenceDTO) {
        AttendenceResponseDTO responseDTO = adminAttendService.updateAttendence(attendId, updateAttendenceDTO);
        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/reset-attendence")
    public ResponseEntity<String> resetAttendence() {
        String result = adminAttendService.resetAttendence();
        return ResponseEntity.ok(result);
    }
}
