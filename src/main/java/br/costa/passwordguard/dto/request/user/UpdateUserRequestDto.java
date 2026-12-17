package br.costa.passwordguard.dto.request.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequestDto(

        @NotBlank(message = "Full name is required.")
        @Size(
                min = 2,
                max = 100,
                message = "Full name must be between {min} and {max} characters"
        )
        String fullName,

        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        String email

) {
}
