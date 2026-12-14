package apptive.attendence.controller;

import apptive.attendence.dto.request.SignupRequestDTO;
import apptive.attendence.dto.request.UserRequestDTO;
import apptive.attendence.dto.response.ProfileResponseDTO;
import apptive.attendence.dto.response.UserResponseDTO;
import apptive.attendence.security.UserInfoDetail;
import apptive.attendence.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api")
@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/signup")
    public ResponseEntity<String> signup(@RequestBody SignupRequestDTO signupRequestDTO) {
        userService.signup(signupRequestDTO);
        return ResponseEntity.ok().body("Signup Successful");
    }

    @GetMapping("/profile")
    public ResponseEntity<ProfileResponseDTO> getProfile(@AuthenticationPrincipal UserInfoDetail user) {
        String userEmail = user.getUsername();
        ProfileResponseDTO profile = userService.getProfile(userEmail);
        return ResponseEntity.ok().body(profile);
    }

    @PutMapping("/profile")
    public ResponseEntity<ProfileResponseDTO> updateProfile(@AuthenticationPrincipal UserInfoDetail user, @RequestBody UserRequestDTO userRequestDTO) {
        String userEmail = user.getUsername();
        ProfileResponseDTO newProfile = userService.updateProfile(userEmail, userRequestDTO);
        return ResponseEntity.ok().body(newProfile);
    }
}
