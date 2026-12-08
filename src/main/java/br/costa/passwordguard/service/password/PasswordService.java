package br.costa.passwordguard.service.password;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.response.PasswordResponseDto;
import br.costa.passwordguard.repository.PasswordRepository;
import br.costa.passwordguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PasswordService {

    private final UserRepository userRepository;
    private final PasswordRepository passwordRepository;
    private final EncriptPass  encriptPass;

    public PasswordResponseDto create(PasswordRequestDto dto, Integer id) {

        if(!userRepository.existsById(id)){
            throw new RuntimeException("User not found");
        }


       String passEncripted = encriptPass.encript(dto.password());


    }

}
