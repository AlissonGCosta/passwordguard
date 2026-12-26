package br.costa.passwordguard.controller;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.response.PasswordResponseDto;
import br.costa.passwordguard.service.password.PasswordService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/v1/passwords")
@RestController
@RequiredArgsConstructor
@Validated
public class PasswordController {

    private final PasswordService passwordService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public PasswordResponseDto register(@RequestBody @Validated PasswordRequestDto passwordRequestDto,
                                        @AuthenticationPrincipal Jwt jwt) {
        Integer id = Integer.valueOf(jwt.getSubject());

       return passwordService.create(passwordRequestDto, id);
    }


    @GetMapping()
    @ResponseStatus(HttpStatus.OK)
    public List<PasswordResponseDto> findAll(@AuthenticationPrincipal Jwt jwt) {

        Integer id = Integer.valueOf(jwt.getSubject());

        return passwordService.findAll(id);
    }

    @GetMapping("/show")
    @ResponseStatus(HttpStatus.OK)
    public List<PasswordResponseDto> showFindAll(@AuthenticationPrincipal Jwt jwt) {

        Integer id = Integer.valueOf(jwt.getSubject());

        return passwordService.showFindAll(id);
    }

    @PutMapping("/{passwordId}")
    @ResponseStatus(HttpStatus.OK)
    public PasswordResponseDto updatePassword(@AuthenticationPrincipal Jwt jwt,
                                              @PathVariable Integer passwordId,
                                              @RequestBody @Validated PasswordRequestDto dto) {

        Integer userId = Integer.valueOf(jwt.getSubject());

        return passwordService.updatePassword(userId, passwordId, dto);
    }

    @DeleteMapping("/{passwordId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePassword(@AuthenticationPrincipal Jwt jwt , @PathVariable Integer passwordId) {

        Integer id = Integer.valueOf(jwt.getSubject());

        passwordService.deletePassword(id, passwordId);
    }


}
