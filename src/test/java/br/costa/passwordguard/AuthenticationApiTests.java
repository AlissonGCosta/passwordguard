package br.costa.passwordguard;

import br.costa.passwordguard.dto.response.LoginResponseDto;
import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthenticationApiTests extends ApiTestSupport {

    @Test
    void validCredentialsReturnASignedBearerTokenWithAccountIdAndRoles() throws Exception {
        var user = saveUser("login@example.test");

        var result = mvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", user.getEmail(), "password", LOGIN_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        var response = jsonMapper.readValue(result.getResponse().getContentAsString(), LoginResponseDto.class);
        var jwt = jwtDecoder.decode(response.accessToken());
        assertEquals(user.getId().toString(), jwt.getSubject());
        assertEquals("passwordguard", jwt.getClaimAsString("iss"));
        assertEquals("HS256", jwt.getHeaders().get("alg").toString());
        assertEquals(java.util.List.of("ROLE_USER"), jwt.getClaimAsStringList("roles"));
        assertEquals(900, Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()).getSeconds());
        assertFalse(jwt.getClaims().containsKey("password"));
        assertFalse(jwt.getClaims().containsKey("confirmPassword"));
        assertNull(result.getRequest().getSession(false));
        assertNull(result.getResponse().getCookie("JSESSIONID"));
    }

    @Test
    void wrongPasswordIsRejectedWithoutReturningAToken() throws Exception {
        var user = saveUser("wrong-password@example.test");

        mvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", user.getEmail(), "password", "WrongSyntheticValue"))))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @Test
    void unknownEmailReturnsTheSameGenericAuthenticationError() throws Exception {
        String email = "unknown@example.test";

        mvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", LOGIN_PASSWORD))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(content().string(not(containsString(email))))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @ParameterizedTest
    @MethodSource("invalidCredentials")
    void invalidLoginFieldsReturnStandardValidationErrors(Map<String, String> body) throws Exception {
        mvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors").isArray());
    }

    static Stream<Map<String, String>> invalidCredentials() {
        return Stream.of(
                Map.of(),
                Map.of("email", "login@example.test"),
                Map.of("password", LOGIN_PASSWORD),
                Map.of("email", "", "password", LOGIN_PASSWORD),
                Map.of("email", "invalid-email", "password", LOGIN_PASSWORD),
                Map.of("email", "login@example.test", "password", "   ")
        );
    }

    @Test
    void malformedJsonReturnsAStandardBadRequest() throws Exception {
        mvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void missingBodyReturnsAStandardBadRequest() throws Exception {
        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void unsupportedContentTypeReturnsAStandardError() throws Exception {
        mvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("synthetic"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }
}
