package br.costa.passwordguard.controller;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.response.PasswordResponseDto;
import br.costa.passwordguard.service.password.PasswordService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/v1/passwords")
@RestController
@RequiredArgsConstructor
@Validated
public class PasswordController {

    private final PasswordService passwordService;

    @PostMapping("/register/{id}")
    @ResponseStatus(HttpStatus.CREATED)
    public PasswordResponseDto register(@RequestBody @Validated PasswordRequestDto passwordRequestDto,@PathVariable Integer id) {

       return passwordService.create(passwordRequestDto, id);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public List<PasswordResponseDto> findAll(@PathVariable Integer id) {
        return passwordService.findAll(id);
    }

    @PutMapping("/{userId}/{passwordId}")
    @ResponseStatus(HttpStatus.OK)
    public PasswordResponseDto updatePassword(@PathVariable Integer userId,
                                              @PathVariable Integer passwordId,
                                              @RequestBody @Validated PasswordRequestDto dto) {
        return passwordService.updatePassword(userId, passwordId, dto);
    }

    @DeleteMapping("/{userId}/{passwordId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePassword(@PathVariable Integer userId, @PathVariable Integer passwordId) {
        passwordService.deletePassword(userId, passwordId);
    }


}
