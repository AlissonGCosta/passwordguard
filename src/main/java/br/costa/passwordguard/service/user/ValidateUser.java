package br.costa.passwordguard.service.user;

import br.costa.passwordguard.dto.request.user.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UpdateUserRequestDto;
import br.costa.passwordguard.dto.request.user.UserRequestDto;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.exception.EmailAlreadyExistsException;
import br.costa.passwordguard.exception.InvalidCurrentPasswordException;
import br.costa.passwordguard.exception.PasswordMismatchException;
import br.costa.passwordguard.exception.PasswordTooLongException;
import br.costa.passwordguard.exception.ResourceNotFoundException;
import br.costa.passwordguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@RequiredArgsConstructor
@Component
public class ValidateUser {

    private final UserRepository userRepository;
    private final PasswordEncript passwordEncript;

    public void validateUser(UserRequestDto dto) {

        validatePasswordByteLiength(dto.password());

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

        validatePasswordByteLiength(dto.newPassword());

        if (!dto.newPassword().equals(dto.confirmPassword())) {
            throw new PasswordMismatchException();
        }

        if (!passwordEncript.matches(dto.currentPassword(), user.getPassword())) {
            throw new InvalidCurrentPasswordException();
        }
    }

    private void validatePasswordByteLiength(String pass){
        if(pass.getBytes(StandardCharsets.UTF_8).length > 72){
            throw new PasswordTooLongException();
        }
    }

}
