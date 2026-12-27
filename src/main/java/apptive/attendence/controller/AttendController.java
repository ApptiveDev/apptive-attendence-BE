package apptive.attendence.controller;

import apptive.attendence.dto.request.AbsentDocumentRequestDTO;
import apptive.attendence.dto.request.CodeDTO;
import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.PresignedURLDTO;
import apptive.attendence.security.UserInfoDetail;
import apptive.attendence.service.AttendService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendController {

    private final AttendService attendService;

    @PostMapping("/{scheduleId}/check")
    public ResponseEntity<String> checkAttendance(@RequestBody CodeDTO code, @PathVariable("scheduleId") Long scheduleId, @AuthenticationPrincipal UserInfoDetail user) {
        String userEmail = user.getUsername();
        String answer = attendService.checkCode(code, scheduleId, userEmail);
        return ResponseEntity.ok(answer);
    }

    @PatchMapping("/absent/{absentId}/document")
    public ResponseEntity<PresignedURLDTO> absentProve(@PathVariable Long absentId, @RequestBody AbsentDocumentRequestDTO request, @AuthenticationPrincipal UserInfoDetail user) {
        String userEmail = user.getUsername();
        PresignedURLDTO presignedURL = attendService.uploadAbsentProveDocument(absentId, request, userEmail);
        return ResponseEntity.ok(presignedURL);
    }

    @GetMapping("/absent/{absentId}/document")
    public ResponseEntity<PresignedURLDTO> getAbsentProve(@PathVariable Long absentId, @AuthenticationPrincipal UserInfoDetail user) {
        String userEmail = user.getUsername();
        PresignedURLDTO presignedURL = attendService.getAbsentProveDocument(absentId, userEmail);
        return ResponseEntity.ok(presignedURL);
    }

    @PostMapping("/absent/reason")
    public ResponseEntity<String> absentReason(@RequestBody NotAttendenceRequestDTO requestDTO, @AuthenticationPrincipal UserInfoDetail user) {
        String userEmail = user.getUsername();
        String result = attendService.uploadNotAttendenceReason(requestDTO, userEmail);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/attendence")
    public ResponseEntity<List<AttendenceResponseDTO>> getAttendance(@AuthenticationPrincipal UserInfoDetail user) {
        String userEmail = user.getUsername();
        List<AttendenceResponseDTO> responseDTOS = attendService.AttendenceList(userEmail);
        return ResponseEntity.ok(responseDTOS);
    }
}
