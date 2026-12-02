package br.costa.passwordguard.dto.request;

import jakarta.validation.constraints.NotBlank;

public record PasswordRequestDto(
        @NotBlank(message = "Password title is required.")
        String titlePassword,

        String observation,

        @NotBlank(message = "Password is required.")
        String password
) {
}
