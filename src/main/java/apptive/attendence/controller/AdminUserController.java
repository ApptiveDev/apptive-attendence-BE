package apptive.attendence.controller;

import apptive.attendence.dto.request.PenaltyRequestDTO;
import apptive.attendence.dto.request.RoleRequestDTO;
import apptive.attendence.dto.response.AttendenceResponseDTO;
import apptive.attendence.dto.response.PenaltyResponseDTO;
import apptive.attendence.dto.response.UserResponseDTO;
import apptive.attendence.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminUserController {
    private final AdminUserService adminUserService;

    @GetMapping("/users")
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        List<UserResponseDTO> allUsers = adminUserService.getAllUsers();
        return ResponseEntity.ok(allUsers);
    }

    @PatchMapping("/users/{userId}/role")
    public ResponseEntity<UserResponseDTO> updateRole(@PathVariable Long userId, @RequestBody RoleRequestDTO roleRequestDTO) {
        UserResponseDTO updatedUser = adminUserService.updateRole(userId, roleRequestDTO);
        return ResponseEntity.ok(updatedUser);
    }

    @GetMapping("/{userId}/attendencies")
    public ResponseEntity<List<AttendenceResponseDTO>> getAttendences(@PathVariable Long userId) {
        List<AttendenceResponseDTO> eachUserAttends = adminUserService.getAllAttendences(userId);
        return ResponseEntity.ok(eachUserAttends);
    }

    @GetMapping("/penalties")
    public ResponseEntity<List<PenaltyResponseDTO>> getAllPenalties() {
        List<PenaltyResponseDTO> allPenalties = adminUserService.getAllPenalties();
        return ResponseEntity.ok(allPenalties);
    }

    @PostMapping("/penalty")
    public ResponseEntity<PenaltyRequestDTO> addPenalty(@RequestBody PenaltyRequestDTO penaltyRequestDTO) {
        PenaltyRequestDTO penalties = adminUserService.addPenalty(penaltyRequestDTO);
        return ResponseEntity.ok(penalties);
    }

    @DeleteMapping("/penalty/{penalty-id}")
    public ResponseEntity<String> deletePenalty(@PathVariable("penalty-id") long penalty_id) {
        adminUserService.deletePenalty(penalty_id);
        return ResponseEntity.ok("Delete penalty with id " + penalty_id);
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<String> deleteUser(@PathVariable("userId") long userId) {
        adminUserService.deleteUser(userId);
        return ResponseEntity.ok("Delete user with id " + userId);
    }
}
