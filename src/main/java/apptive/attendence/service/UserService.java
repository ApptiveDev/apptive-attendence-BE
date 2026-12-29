package apptive.attendence.service;

import apptive.attendence.dto.request.SignupRequestDTO;
import apptive.attendence.dto.request.UserRequestDTO;
import apptive.attendence.dto.response.ProfileResponseDTO;
import apptive.attendence.dto.response.UserResponseDTO;
import apptive.attendence.entity.Users;
import apptive.attendence.exception.DuplicateEmailException;
import apptive.attendence.exception.UserNotFoundException;
import apptive.attendence.repository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void signup(SignupRequestDTO signupRequestDTO) {
        if (usersRepository.findByEmail(signupRequestDTO.email()).isPresent()) {
            throw new DuplicateEmailException();
        }

        Users newUser = Users.builder()
                .name(signupRequestDTO.name())
                .email(signupRequestDTO.email())
                .password(passwordEncoder.encode(signupRequestDTO.password()))
                .part(signupRequestDTO.part())
                .generation(signupRequestDTO.generation())
                .studentId(signupRequestDTO.studentId())
                .department(signupRequestDTO.department())
                .profilePhotoURL(null)
                .build();
        usersRepository.save(newUser);
    }

    @Transactional(readOnly = true)
    public ProfileResponseDTO getProfile(String userEmail) {
        Users user = usersRepository.findByEmail(userEmail).orElse(null);
        if (user == null) {
            throw new UserNotFoundException();
        }

        return ProfileResponseDTO.from(user);
    }

    @Transactional
    public ProfileResponseDTO updateProfile(String userEmail, UserRequestDTO userRequestDTO) {
        Users user = usersRepository.findByEmail(userEmail).orElse(null);

        if (user == null) {
            throw new UserNotFoundException();
        }

        user.updateUser(userRequestDTO);
        usersRepository.save(user);
        return ProfileResponseDTO.from(user);
    }
}
