package br.costa.passwordguard.service.user;

import br.costa.passwordguard.dto.request.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.UpdateUserRequestDto;
import br.costa.passwordguard.dto.request.UserRequestDto;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class ValidateUser {

    private final UserRepository userRepository;
    private final PasswordEncript passwordEncript;

    public void validateUser(UserRequestDto dto) {

        if(!dto.confirmPassword().equals(dto.password())) {
            throw new RuntimeException("Passwords don't match");
        }

        if(userRepository.existsByEmail(dto.email())){
            throw new RuntimeException("Email already exists");
        }


    }


    public void validateUserUpdate(UpdateUserRequestDto dto, Integer id) {

        UserEntity userEntity = userRepository.findById(id)
                .orElseThrow(()-> new RuntimeException("User not found!"));

        if(!dto.email().equals(userEntity.getEmail())){
            if(userRepository.existsByEmail(dto.email())){
                throw new RuntimeException("Email already exists");
            }
        }
    }

    public void validateUserPasswordUpdate(UpdateUserPasswordRequestDto dto, UserEntity user) {
        if (!dto.newPassword().equals(dto.confirmPassword())) {
            throw new RuntimeException("New password and confirmation don't match.");
        }

        if (!passwordEncript.matches(dto.currentPassword(), user.getPassword())) {
            throw new RuntimeException("Current password is incorrect.");
        }
    }

}
