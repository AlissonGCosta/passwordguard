package br.costa.passwordguard.security.service.auth;


import br.costa.passwordguard.dto.request.LoginRequestDto;
import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;

    public Authentication login(LoginRequestDto dto){
        UsernamePasswordAuthenticationToken authenticationRequest =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        dto.email(),
                        dto.password()
                );

        return  authenticationManager.authenticate(authenticationRequest);
    }
}
