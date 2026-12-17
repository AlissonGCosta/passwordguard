package br.costa.passwordguard.dto.request.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserPasswordRequestDto(
        @NotBlank(message = "Current password is required.")
        String currentPassword,

        @NotBlank(message = "New password is required.")
        @Size(
                min = 8,
                max = 32,
                message = "The password must be between {min} and {max} characters"
        )
        String newPassword,

        @NotBlank(message = "Password confirmation is required.")
        String confirmPassword
) {
}
