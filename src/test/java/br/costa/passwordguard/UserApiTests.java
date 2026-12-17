package br.costa.passwordguard;

import br.costa.passwordguard.dto.request.user.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UpdateUserRequestDto;
import br.costa.passwordguard.dto.request.user.UserRequestDto;
import br.costa.passwordguard.dto.response.UserResponse;
import br.costa.passwordguard.entity.userenum.UserEnum;
import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserApiTests extends ApiTestSupport {

    @Test
    void registrationStoresABcryptHashAndReturnsOnlyPublicAccountData() throws Exception {
        var dto = new UserRequestDto("Registered user", "register@example.test",
                LOGIN_PASSWORD, LOGIN_PASSWORD);

        var result = mvc.perform(post("/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value(dto.email()))
                .andExpect(jsonPath("$.userRole").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.confirmPassword").doesNotExist())
                .andReturn();

        var response = jsonMapper.readValue(result.getResponse().getContentAsString(), UserResponse.class);
        var stored = userRepository.findById(response.id()).orElseThrow();
        assertNotEquals(LOGIN_PASSWORD, stored.getPassword());
        assertTrue(passwordEncoder.matches(LOGIN_PASSWORD, stored.getPassword()));
        assertEquals(UserEnum.USER, stored.getUserRole());
        assertNotNull(stored.getCreatedAt());
        assertNotNull(stored.getUpdatedAt());
    }

    @Test
    void duplicateEmailReturnsConflictAndDoesNotCreateAnotherAccount() throws Exception {
        var existing = saveUser("duplicate@example.test");
        var dto = new UserRequestDto("Other name", existing.getEmail(), LOGIN_PASSWORD, LOGIN_PASSWORD);

        mvc.perform(post("/v1/users/register").contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));

        assertEquals(1, userRepository.count());
        assertEquals(existing.getFullName(), userRepository.findById(existing.getId()).orElseThrow().getFullName());
    }

    @Test
    void mismatchedRegistrationPasswordsAreRejectedBeforePersistence() throws Exception {
        var dto = new UserRequestDto("Synthetic name", "mismatch@example.test",
                LOGIN_PASSWORD, "DifferentSyntheticValue");

        mvc.perform(post("/v1/users/register").contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORDS_DO_NOT_MATCH"));

        assertEquals(0, userRepository.count());
    }

    @Test
    void invalidRegistrationFieldsReturnValidationErrors() throws Exception {
        var dto = new UserRequestDto(" ", "invalid-email", "short", "");

        mvc.perform(post("/v1/users/register").contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors").isArray());

        assertEquals(0, userRepository.count());
    }

    @Test
    void administratorCanListAccountsWithoutPasswordHashes() throws Exception {
        var admin = saveUser("admin-list@example.test", UserEnum.ADMIN);
        saveUser("other-list@example.test");

        mvc.perform(asUser(get("/v1/users"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].password").isEmpty());
    }

    @Test
    void regularUserCannotListAllAccounts() throws Exception {
        var user = saveUser("restricted-list@example.test");

        mvc.perform(asUser(get("/v1/users"), user))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void administratorCanReadAnAccountWithoutExposingItsHash() throws Exception {
        var user = saveUser("read-account@example.test", UserEnum.ADMIN);

        mvc.perform(asUser(get("/v1/users/{id}", user.getId()), user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void administratorReceivesNotFoundForAnUnknownAccount() throws Exception {
        var admin = saveUser("read-admin@example.test", UserEnum.ADMIN);

        mvc.perform(asUser(get("/v1/users/{id}", Integer.MAX_VALUE), admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void updateChangesOnlyTheAccountIdentifiedByTheJwt() throws Exception {
        var user = saveUser("update@example.test");
        var other = saveUser("untouched@example.test");
        var dto = new UpdateUserRequestDto("Updated name", "changed@example.test");

        mvc.perform(asUser(put("/v1/users"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.email").value(dto.email()));

        var stored = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(dto.fullName(), stored.getFullName());
        assertEquals(dto.email(), stored.getEmail());
        assertTrue(passwordEncoder.matches(LOGIN_PASSWORD, stored.getPassword()));
        assertEquals(other.getEmail(), userRepository.findById(other.getId()).orElseThrow().getEmail());
    }

    @Test
    void updateCanKeepTheCurrentEmail() throws Exception {
        var user = saveUser("same-email@example.test");
        var dto = new UpdateUserRequestDto("Updated same account", user.getEmail());

        mvc.perform(asUser(put("/v1/users"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isOk());

        assertEquals(1, userRepository.count());
    }

    @Test
    void duplicateEmailDuringUpdatePreservesBothAccounts() throws Exception {
        var user = saveUser("original-email@example.test");
        var other = saveUser("occupied-email@example.test");

        mvc.perform(asUser(put("/v1/users"), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new UpdateUserRequestDto("Changed", other.getEmail()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));

        assertEquals(user.getEmail(), userRepository.findById(user.getId()).orElseThrow().getEmail());
        assertEquals(2, userRepository.count());
    }

    @Test
    void invalidUpdateIsRejectedWithoutChangingTheAccount() throws Exception {
        var user = saveUser("invalid-update@example.test");

        mvc.perform(asUser(put("/v1/users"), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new UpdateUserRequestDto("", "invalid-email"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        assertEquals(user.getEmail(), userRepository.findById(user.getId()).orElseThrow().getEmail());
    }

    @Test
    void passwordChangeReturnsOkAndTheNewCredentialsWork() throws Exception {
        var user = saveUser("change-password@example.test");
        String newPassword = "NewSyntheticPass123!";
        var dto = new UpdateUserPasswordRequestDto(LOGIN_PASSWORD, newPassword, newPassword);

        mvc.perform(asUser(patch("/v1/users/password"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        var stored = userRepository.findById(user.getId()).orElseThrow();
        assertTrue(passwordEncoder.matches(newPassword, stored.getPassword()));
        assertFalse(passwordEncoder.matches(LOGIN_PASSWORD, stored.getPassword()));

        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", user.getEmail(), "password", newPassword))))
                .andExpect(status().isOk());

        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", user.getEmail(), "password", LOGIN_PASSWORD))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongCurrentPasswordIsRejectedAndTheOldHashIsPreserved() throws Exception {
        var user = saveUser("wrong-current@example.test");
        var dto = new UpdateUserPasswordRequestDto("WrongSynthetic", "NewSynthetic123!", "NewSynthetic123!");

        mvc.perform(asUser(patch("/v1/users/password"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));

        assertEquals(user.getPassword(), userRepository.findById(user.getId()).orElseThrow().getPassword());
    }

    @Test
    void mismatchedNewPasswordsAreRejectedWithoutChangingTheHash() throws Exception {
        var user = saveUser("mismatched-new@example.test");
        var dto = new UpdateUserPasswordRequestDto(LOGIN_PASSWORD, "NewSynthetic123!", "OtherSynthetic123!");

        mvc.perform(asUser(patch("/v1/users/password"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORDS_DO_NOT_MATCH"));

        assertEquals(user.getPassword(), userRepository.findById(user.getId()).orElseThrow().getPassword());
    }

    @Test
    void shortNewPasswordReturnsValidationError() throws Exception {
        var user = saveUser("short-new@example.test");

        mvc.perform(asUser(patch("/v1/users/password"), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new UpdateUserPasswordRequestDto(LOGIN_PASSWORD, "short", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
