package br.costa.passwordguard.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenErrors;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class ApiSecurityErrorHandlerTests {

    private final ApiSecurityErrorHandler handler =
            new ApiSecurityErrorHandler(JsonMapper.builder().build());

    @Test
    void missingAuthenticationProducesA401ProblemAndABearerChallenge() {
        assertAuthenticationError(
                new InsufficientAuthenticationException("Synthetic missing authentication"), 401);
    }

    @Test
    void anInvalidBearerTokenProducesA401ProblemAndABearerChallenge() {
        assertAuthenticationError(new OAuth2AuthenticationException(
                BearerTokenErrors.invalidToken("Synthetic invalid token")), 401);
    }

    @Test
    void malformedBearerRequestsPreserveTheProtocolBadRequestStatus() {
        assertAuthenticationError(new OAuth2AuthenticationException(
                BearerTokenErrors.invalidRequest("Synthetic malformed authentication request")), 400);
    }

    @Test
    void accessDeniedProducesA403ProblemWithoutThrowingDuringSerialization() {
        var request = new MockHttpServletRequest("GET", "/v1/users");
        var response = new MockHttpServletResponse();

        assertAll(
                () -> assertDoesNotThrow(() -> handler.handle(
                        request, response, new AccessDeniedException("Synthetic access denied"))),
                () -> assertEquals(403, response.getStatus()),
                () -> assertTrue(MediaType.parseMediaType(response.getContentType())
                        .isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        );
    }

    private void assertAuthenticationError(AuthenticationException exception, int expectedStatus) {
        var request = new MockHttpServletRequest("GET", "/v1/passwords");
        var response = new MockHttpServletResponse();

        assertAll(
                () -> assertDoesNotThrow(() -> handler.commence(request, response, exception)),
                () -> assertEquals(expectedStatus, response.getStatus()),
                () -> {
                    String challenge = response.getHeader(HttpHeaders.WWW_AUTHENTICATE);
                    assertNotNull(challenge);
                    assertTrue(challenge.startsWith("Bearer"),
                            "A JWT API must advertise the Bearer authentication scheme.");
                }
        );
    }
}
