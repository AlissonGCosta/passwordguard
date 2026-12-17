package br.costa.passwordguard.dto.response;

public record LoginResponseDto(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
