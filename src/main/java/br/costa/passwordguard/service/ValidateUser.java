package br.costa.passwordguard.service;

import br.costa.passwordguard.dto.request.UserRequestDto;
import br.costa.passwordguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class ValidateUser {

    private final UserRepository userRepository;

    public void validateUser(UserRequestDto dto) {

        if(!dto.confirmPassword().equals(dto.password())) {
            throw new RuntimeException("Passwords don't match");
        }

        if(userRepository.existsByEmail(dto.email())){
            throw new RuntimeException("Email already exists");
        }


    }
}
