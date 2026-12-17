package br.costa.passwordguard.exception;

import br.costa.passwordguard.dto.response.ValidationError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApiErrorFactoryTests {

    @Test
    void createsAProblemThatCanBeSerializedByBothMvcAndSecurityFilters() {
        var problem = ApiErrorFactory.create(HttpStatus.UNAUTHORIZED,
                "Authentication is required.", "AUTHENTICATION_REQUIRED", "/v1/passwords");

        assertEquals(401, problem.getStatus());
        assertEquals("AUTHENTICATION_REQUIRED", problem.getProperties().get("code"));
        var body = assertDoesNotThrow(() -> ApiErrorFactory.toMap(problem));
        assertTrue(body.get("type") == null || "about:blank".equals(body.get("type")));
        assertEquals(401, body.get("status"));
        assertEquals("/v1/passwords", body.get("path"));
    }

    @Test
    void flattensExtensionsAndPreservesValidationFields() {
        var problem = ApiErrorFactory.create(HttpStatus.BAD_REQUEST,
                "Request validation failed.", "VALIDATION_ERROR", "/v1/users/register");
        var errors = List.of(new ValidationError("email", "Enter a valid email address."));
        problem.setProperty("errors", errors);

        var body = ApiErrorFactory.toMap(problem);
        assertEquals("VALIDATION_ERROR", body.get("code"));
        assertEquals(errors, body.get("errors"));
        assertFalse(body.containsKey("properties"));
        assertFalse(body.containsKey("exception"));
        assertFalse(body.containsKey("trace"));
    }
}
