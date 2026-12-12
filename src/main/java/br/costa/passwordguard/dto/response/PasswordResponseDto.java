package br.costa.passwordguard.dto.response;

public record PasswordResponseDto(

        Integer id,
        String titlePassword,
        String observation,
        String password
) {
}
