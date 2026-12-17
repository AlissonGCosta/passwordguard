package br.costa.passwordguard;

import br.costa.passwordguard.dto.request.user.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UserRequestDto;
import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PasswordByteLimitApiTests extends ApiTestSupport {

    static Stream<String> oversizedPasswords() {
        return Stream.of("\u6f22".repeat(24) + "a", "\u6f22".repeat(25));
    }

    @Test
    void registrationAcceptsExactly72Utf8Bytes() throws Exception {
        String password = "\u6f22".repeat(24);
        String email = "exact-byte-limit@example.test";
        var dto = new UserRequestDto("Byte limit test user", email, password, password);

        mvc.perform(post("/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isCreated());

        var stored = userRepository.findByEmail(email).orElseThrow();
        assertTrue(passwordEncoder.matches(password, stored.getPassword()));
    }

    @ParameterizedTest(name = "Registration rejects oversized UTF-8 case {index}")
    @MethodSource("oversizedPasswords")
    void registrationRejectsOversizedPasswordsWithoutPersistingAnAccount(String password) throws Exception {
        String email = "oversized-registration@example.test";
        var dto = new UserRequestDto("Byte limit test user", email, password, password);

        mvc.perform(post("/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PASSWORD_TOO_LONG"))
                .andExpect(jsonPath("$.detail").value("Password must not exceed 72 bytes in UTF-8."))
                .andExpect(jsonPath("$.path").value("/v1/users/register"));

        assertFalse(userRepository.existsByEmail(email));
    }

    @Test
    void passwordChangeAcceptsExactly72Utf8Bytes() throws Exception {
        var user = saveUser("exact-byte-password-change@example.test");
        String newPassword = "\u6f22".repeat(24);
        var dto = new UpdateUserPasswordRequestDto(LOGIN_PASSWORD, newPassword, newPassword);

        mvc.perform(asUser(patch("/v1/users/password"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        var stored = userRepository.findById(user.getId()).orElseThrow();
        assertTrue(passwordEncoder.matches(newPassword, stored.getPassword()));
    }

    @ParameterizedTest(name = "Password change rejects oversized UTF-8 case {index}")
    @MethodSource("oversizedPasswords")
    void passwordChangeRejectsOversizedPasswordsWithoutChangingTheHash(String newPassword) throws Exception {
        var user = saveUser("oversized-password-change@example.test");
        String originalHash = user.getPassword();
        var dto = new UpdateUserPasswordRequestDto(LOGIN_PASSWORD, newPassword, newPassword);

        mvc.perform(asUser(patch("/v1/users/password"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PASSWORD_TOO_LONG"))
                .andExpect(jsonPath("$.detail").value("Password must not exceed 72 bytes in UTF-8."))
                .andExpect(jsonPath("$.path").value("/v1/users/password"));

        assertEquals(originalHash, userRepository.findById(user.getId()).orElseThrow().getPassword());
    }
}
