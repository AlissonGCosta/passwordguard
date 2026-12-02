package br.costa.passwordguard.mapper;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.request.UserRequestDto;
import br.costa.passwordguard.dto.response.UserResponse;
import br.costa.passwordguard.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse responseCreate(UserEntity user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getUserRole()
        );
    }
}
