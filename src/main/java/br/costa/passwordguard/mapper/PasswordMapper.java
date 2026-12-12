package br.costa.passwordguard.mapper;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.response.PasswordResponseDto;
import br.costa.passwordguard.entity.PasswordEntity;
import br.costa.passwordguard.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class PasswordMapper {

    public PasswordResponseDto responseCreate(PasswordEntity password) {
        return new PasswordResponseDto(
                password.getId(),
                password.getTitlePassword(),
                password.getObservation(),
                password.getPassword()
        );
    }

    public PasswordEntity dtoToPasswordEntity(PasswordRequestDto dto, UserEntity user, String password) {
        return PasswordEntity.builder()
                .titlePassword(dto.titlePassword())
                .observation(dto.observation())
                .password(password)
                .userEntity(user)
                .build();
    }
}
