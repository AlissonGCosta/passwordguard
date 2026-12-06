package br.costa.passwordguard.mapper;

import br.costa.passwordguard.config.PasswordConfig;
import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.request.UserRequestDto;
import br.costa.passwordguard.dto.response.UserResponse;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.entity.userenum.UserEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class UserMapper {




    public UserResponse entityToResponse(UserEntity user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getUserRole()
        );
    }

    public UserEntity dtoToUserEntity(UserRequestDto dto, String password) {
        return UserEntity.builder()
                .fullName(dto.fullName())
                .email(dto.email())
                .password(password)
                .userRole(UserEnum.USER)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }
}
