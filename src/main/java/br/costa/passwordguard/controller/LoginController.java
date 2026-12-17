package br.costa.passwordguard.controller;

import br.costa.passwordguard.dto.request.LoginRequestDto;
import br.costa.passwordguard.dto.response.LoginResponseDto;
import br.costa.passwordguard.security.service.auth.AuthenticationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("v1/auth")
@RequiredArgsConstructor
@Validated
public class LoginController {

    private final AuthenticationService authenticationService;

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public LoginResponseDto login(@RequestBody @Valid LoginRequestDto dto){

        return authenticationService.login(dto);
    }

}
