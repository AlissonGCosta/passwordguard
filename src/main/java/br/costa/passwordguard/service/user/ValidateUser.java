package br.costa.passwordguard.service.user;

import br.costa.passwordguard.dto.request.user.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UpdateUserRequestDto;
import br.costa.passwordguard.dto.request.user.UserRequestDto;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.exception.EmailAlreadyExistsException;
import br.costa.passwordguard.exception.InvalidCurrentPasswordException;
import br.costa.passwordguard.exception.PasswordMismatchException;
import br.costa.passwordguard.exception.ResourceNotFoundException;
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
            throw new PasswordMismatchException();
        }

        if(userRepository.existsByEmail(dto.email())){
            throw new EmailAlreadyExistsException();
        }


    }


    public void validateUserUpdate(UpdateUserRequestDto dto, Integer id) {

        UserEntity userEntity = userRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("User"));

        if(!dto.email().equals(userEntity.getEmail())){
            if(userRepository.existsByEmail(dto.email())){
                throw new EmailAlreadyExistsException();
            }
        }
    }

    public void validateUserPasswordUpdate(UpdateUserPasswordRequestDto dto, UserEntity user) {
        if (!dto.newPassword().equals(dto.confirmPassword())) {
            throw new PasswordMismatchException();
        }

        if (!passwordEncript.matches(dto.currentPassword(), user.getPassword())) {
            throw new InvalidCurrentPasswordException();
        }
    }

}
