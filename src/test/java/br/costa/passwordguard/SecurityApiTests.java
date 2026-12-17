package br.costa.passwordguard;

import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import br.costa.passwordguard.security.service.model.CustomUserDetails;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecurityApiTests extends ApiTestSupport {

    @ParameterizedTest
    @CsvSource({
            "GET,/v1/users",
            "GET,/v1/passwords",
            "POST,/v1/passwords/register",
            "PUT,/v1/users",
            "PATCH,/v1/users/password",
            "DELETE,/v1/users/1",
            "PUT,/v1/passwords/1",
            "DELETE,/v1/passwords/1"
    })
    void anonymousClientsCannotReachProtectedResources(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void aValidJwtAuthenticatesWithoutCreatingASession() throws Exception {
        var user = saveUser("stateless@example.test");

        var result = mvc.perform(asUser(get("/v1/passwords"), user))
                .andExpect(status().isOk())
                .andReturn();

        assertNull(result.getRequest().getSession(false));
        assertNull(result.getResponse().getCookie("JSESSIONID"));
    }

    @Test
    void expiredJwtIsRejectedByTheHttpSecurityFilter() throws Exception {
        var user = saveUser("expired@example.test");
        Instant now = Instant.now();
        String token = signedToken(user.getId().toString(), "passwordguard",
                now.minusSeconds(900), now.minusSeconds(300), List.of("ROLE_USER"));

        mvc.perform(get("/v1/passwords").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void jwtFromAnotherIssuerIsRejectedByTheHttpSecurityFilter() throws Exception {
        var user = saveUser("wrong-issuer@example.test");
        Instant now = Instant.now();
        String token = signedToken(user.getId().toString(), "another-issuer",
                now, now.plusSeconds(900), List.of("ROLE_USER"));

        mvc.perform(get("/v1/passwords").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changingASignedTokenCannotAuthenticateTheRequest() throws Exception {
        var user = saveUser("tampered@example.test");
        String[] parts = tokenFor(user).split("\\.");
        char replacement = parts[2].charAt(0) == 'A' ? 'B' : 'A';
        String token = parts[0] + "." + parts[1] + "." + replacement + parts[2].substring(1);

        mvc.perform(get("/v1/passwords").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void basicCredentialsCannotReplaceTheRequiredBearerToken() throws Exception {
        var user = saveUser("basic-disabled@example.test");
        String basic = Base64.getEncoder().encodeToString(
                (user.getEmail() + ":" + LOGIN_PASSWORD).getBytes(StandardCharsets.UTF_8));

        mvc.perform(get("/v1/passwords").header("Authorization", "Basic " + basic))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anOldAuthenticatedHttpSessionCannotReplaceTheBearerToken() throws Exception {
        var user = saveUser("session-disabled@example.test");
        var details = new CustomUserDetails(user);
        var securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                details, null, details.getAuthorities()));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);

        mvc.perform(get("/v1/passwords").session(session))
                .andExpect(status().isUnauthorized());
    }
}
