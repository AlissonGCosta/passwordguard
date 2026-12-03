package br.costa.passwordguard.dto.response;

import jakarta.validation.constraints.NotBlank;

public record PasswordResponseDto(

        String titlePassword,
        String observation,
        String password
) {
}
