package br.costa.passwordguard.security.service.auth;


import br.costa.passwordguard.dto.request.LoginRequestDto;
import br.costa.passwordguard.dto.response.LoginResponseDto;
import br.costa.passwordguard.security.service.model.CustomUserDetails;
import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

    public LoginResponseDto login(LoginRequestDto dto){
        UsernamePasswordAuthenticationToken authenticationRequest =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        dto.email(),
                        dto.password()
                );

        Authentication authentication = authenticationManager.authenticate(authenticationRequest);

        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();

        Jwt jwt = jwtTokenService.generateToken(user);

        long expireIn = Duration.between(
                jwt.getIssuedAt(),
                jwt.getExpiresAt()
        ).getSeconds();

        return new LoginResponseDto(
                jwt.getTokenValue(),
                "Bearer",
                expireIn
        );
    }
}
