package apptive.attendence.controller;

import apptive.attendence.dto.request.AbsentDocumentRequestDTO;
import apptive.attendence.dto.request.CodeDTO;
import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.PresignedURLDTO;
import apptive.attendence.service.AttendService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendController {

    private final AttendService attendService;

    @PostMapping("/check")
    public ResponseEntity<String> checkAttendance(@RequestBody CodeDTO code) {
        String answer = attendService.checkCode(code);
        return ResponseEntity.ok(answer);
    }

    @PatchMapping("/absent/{absentId}/document")
    public ResponseEntity<PresignedURLDTO> absentProve(@PathVariable Long absentId, @RequestBody AbsentDocumentRequestDTO request) {
        PresignedURLDTO presignedURL = attendService.uploadAbsentProveDocument(absentId, request);
        return ResponseEntity.ok(presignedURL);
    }

    @GetMapping("/absent/{absentId}/document")
    public ResponseEntity<PresignedURLDTO> getAbsentProve(@PathVariable Long absentId) {
        PresignedURLDTO presignedURL = attendService.getAbsentProveDocument(absentId);
        return ResponseEntity.ok(presignedURL);
    }

    @PostMapping("/absent/reason")
    public ResponseEntity<String> absentReason(@RequestBody NotAttendenceRequestDTO requestDTO) {
        String result = attendService.uploadNotAttendenceReason(requestDTO);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{userId}/attendence")
    public ResponseEntity<List<AttendenceResponseDTO>> getAttendance(@PathVariable Long userId) {
        List<AttendenceResponseDTO> responseDTOS = attendService.AttendenceList(userId);
        return ResponseEntity.ok(responseDTOS);
    }
}
