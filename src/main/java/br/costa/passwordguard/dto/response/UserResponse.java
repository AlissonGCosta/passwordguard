package br.costa.passwordguard.dto.response;

import br.costa.passwordguard.entity.userenum.UserEnum;

public record UserResponse(
        Integer id,
        String FullName,
        String email,
        UserEnum userRole
) {
}
