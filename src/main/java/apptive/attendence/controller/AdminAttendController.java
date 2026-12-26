package apptive.attendence.controller;

import apptive.attendence.dto.request.UpdateAttendenceDTO;
import apptive.attendence.dto.response.AdminUpdateAttendenceResponseDTO;
import apptive.attendence.service.AdminAttendService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
 @RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAttendController {

    private final AdminAttendService adminAttendService;

    @GetMapping("/{scheduleId}/create-code")
    public ResponseEntity<String> createCode(@PathVariable("scheduleId") Long scheduleId) {
        String code = adminAttendService.createCode(scheduleId);
        return ResponseEntity.ok(code);
    }

    @PatchMapping("/{attendId}")
    public ResponseEntity<AdminUpdateAttendenceResponseDTO> updateAttendence(@PathVariable("attendId") Long attendId,
                                                                  @RequestBody UpdateAttendenceDTO updateAttendenceDTO) {
        AdminUpdateAttendenceResponseDTO responseDTO = adminAttendService.updateAttendence(attendId, updateAttendenceDTO);
        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/reset-attendence")
    public ResponseEntity<String> resetAttendence() {
        String result = adminAttendService.resetAttendence();
        return ResponseEntity.ok(result);
    }
}
