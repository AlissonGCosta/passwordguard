package br.costa.passwordguard.controller;

import br.costa.passwordguard.dto.request.user.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UpdateUserRequestDto;
import br.costa.passwordguard.dto.request.user.UserRequestDto;
import br.costa.passwordguard.dto.response.UserResponse;
import br.costa.passwordguard.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/users")
@Validated
public class UserController {

    private final UserService userService;

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Integer id) {

        userService.deleteUser(id);

    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<UserResponse> findAll() {
        return userService.findAll();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@RequestBody @Validated UserRequestDto userRequestDto) {
       return userService.createUser(userRequestDto);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public UserResponse findById(@PathVariable Integer id) {
        return userService.findById(id);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public UserResponse updateUser(@PathVariable Integer id, @RequestBody @Validated UpdateUserRequestDto dto) {
        return userService.updateUser(id, dto);
    }

    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.OK)
    public void updateUserPassword(@PathVariable Integer id,
                                   @RequestBody @Validated UpdateUserPasswordRequestDto dto) {
        userService.updateUserPassword(id, dto);
    }

}
