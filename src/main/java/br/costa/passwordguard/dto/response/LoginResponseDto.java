package br.costa.passwordguard.dto.response;

public record LoginResponseDto(
        String accesToken,
        String tokenType,
        long expiresIn
) {
}
