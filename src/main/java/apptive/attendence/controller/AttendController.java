package apptive.attendence.controller;

import apptive.attendence.dto.request.CodeDTO;
import apptive.attendence.dto.request.NotAttendenceRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.service.AttendService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendController {

    private final AttendService attendService;

    @PostMapping("/check")
    public String checkAttendance(@RequestBody CodeDTO code) {

    }

    @PatchMapping("/absent/{absentId}/document")
    public ResponseEntity<String> absentProve(@PathVariable Long absentId, @RequestParam("file") MultipartFile file) {
        String presignedURL = attendService.uploadAbsentProveDocument(absentId, file);
        return ResponseEntity.ok(presignedURL);
    }

    @GetMapping("/absent/{absentId}/document")
    public String getProveDocument(@PathVariable Long absentId) {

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
