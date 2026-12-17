package br.costa.passwordguard;

import br.costa.passwordguard.dto.request.user.UserRequestDto;
import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityRegressionTests extends ApiTestSupport {

    @Test
    void regularUserCannotReadAnotherAccountByChangingTheUrl() throws Exception {
        var caller = saveUser("account-reader@example.test");
        var target = saveUser("private-account@example.test");

        mvc.perform(asUser(get("/v1/users/{id}", target.getId()), caller))
                .andExpect(status().isForbidden());
    }

    @Test
    void legacyDeleteRouteCannotDeleteAnotherAccount() throws Exception {
        var caller = saveUser("account-deleter@example.test");
        var target = saveUser("protected-account@example.test");

        var result = mvc.perform(asUser(delete("/v1/users/{id}", target.getId()), caller)).andReturn();

        assertAll(
                () -> assertEquals(405, result.getResponse().getStatus(),
                        "The removed delete route must reject the request."),
                () -> assertTrue(userRepository.existsById(caller.getId()),
                        "The caller account must be preserved."),
                () -> assertTrue(userRepository.existsById(target.getId()),
                        "The other account must be preserved.")
        );
    }

    @Test
    void clientSuppliedIdCannotRedirectDeletionAwayFromTheJwtOwner() throws Exception {
        var caller = saveUser("jwt-delete-owner@example.test");
        var target = saveUser("query-id-target@example.test");

        var result = mvc.perform(asUser(delete("/v1/users")
                .queryParam("id", target.getId().toString()), caller)).andReturn();

        assertAll(
                () -> assertEquals(204, result.getResponse().getStatus()),
                () -> assertFalse(userRepository.existsById(caller.getId()),
                        "Only the account identified by the JWT must be deleted."),
                () -> assertTrue(userRepository.existsById(target.getId()),
                        "A client-supplied id must not select another account.")
        );
    }

    @Test
    void failedLoginMustNotAdvertiseTheDisabledBasicAuthenticationScheme() throws Exception {
        var user = saveUser("bearer-challenge@example.test");

        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", user.getEmail(), "password", "WrongSyntheticValue"))))
                .andExpect(status().isUnauthorized())
                .andExpect(result -> {
                    String challenge = result.getResponse().getHeader("WWW-Authenticate");
                    assertNotNull(challenge);
                    assertTrue(challenge.startsWith("Bearer"),
                            "The authentication challenge must match the APIs Bearer scheme.");
                });
    }

    @Test
    void unicodePasswordWithinTheCharacterLimitMustNotCauseAServerError() throws Exception {
        String unicodePassword = "\u6f22".repeat(25);
        var dto = new UserRequestDto("Unicode test user", "unicode-limit@example.test",
                unicodePassword, unicodePassword);

        mvc.perform(post("/v1/users/register").contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(result -> assertTrue(result.getResponse().getStatus() < 500,
                        "A password within the declared character limit must not become an HTTP 500."));
    }
}
