package br.costa.passwordguard;

import br.costa.passwordguard.dto.request.LoginRequestDto;
import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UpdateUserPasswordRequestDto;
import br.costa.passwordguard.dto.request.user.UpdateUserRequestDto;
import br.costa.passwordguard.dto.request.user.UserRequestDto;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class RequestValidationTests {

    private static ValidatorFactory factory;
    private static Validator validator;
    private static final String EMAIL = "validation@example.test";
    private static final String PASSWORD = "SyntheticPass123!";

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsInvalidFieldsAtTheRequestBoundary(Object request, String field) {
        assertTrue(validator.validate(request).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals(field)),
                () -> "Expected validation error for field: " + field);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                arguments(new UserRequestDto(null, EMAIL, PASSWORD, PASSWORD), "fullName"),
                arguments(new UserRequestDto("", EMAIL, PASSWORD, PASSWORD), "fullName"),
                arguments(new UserRequestDto(" ", EMAIL, PASSWORD, PASSWORD), "fullName"),
                arguments(new UserRequestDto("A", EMAIL, PASSWORD, PASSWORD), "fullName"),
                arguments(new UserRequestDto("A".repeat(101), EMAIL, PASSWORD, PASSWORD), "fullName"),
                arguments(new UserRequestDto("Name", null, PASSWORD, PASSWORD), "email"),
                arguments(new UserRequestDto("Name", "", PASSWORD, PASSWORD), "email"),
                arguments(new UserRequestDto("Name", "bad-email", PASSWORD, PASSWORD), "email"),
                arguments(new UserRequestDto("Name", EMAIL, null, PASSWORD), "password"),
                arguments(new UserRequestDto("Name", EMAIL, " ", PASSWORD), "password"),
                arguments(new UserRequestDto("Name", EMAIL, "A".repeat(7), PASSWORD), "password"),
                arguments(new UserRequestDto("Name", EMAIL, "A".repeat(33), PASSWORD), "password"),
                arguments(new UserRequestDto("Name", EMAIL, PASSWORD, null), "confirmPassword"),
                arguments(new UserRequestDto("Name", EMAIL, PASSWORD, " "), "confirmPassword"),
                arguments(new UpdateUserRequestDto(null, EMAIL), "fullName"),
                arguments(new UpdateUserRequestDto("A", EMAIL), "fullName"),
                arguments(new UpdateUserRequestDto("A".repeat(101), EMAIL), "fullName"),
                arguments(new UpdateUserRequestDto("Name", "invalid"), "email"),
                arguments(new UpdateUserRequestDto("Name", " "), "email"),
                arguments(new UpdateUserPasswordRequestDto(null, PASSWORD, PASSWORD), "currentPassword"),
                arguments(new UpdateUserPasswordRequestDto(" ", PASSWORD, PASSWORD), "currentPassword"),
                arguments(new UpdateUserPasswordRequestDto(PASSWORD, null, PASSWORD), "newPassword"),
                arguments(new UpdateUserPasswordRequestDto(PASSWORD, "A".repeat(7), PASSWORD), "newPassword"),
                arguments(new UpdateUserPasswordRequestDto(PASSWORD, "A".repeat(33), PASSWORD), "newPassword"),
                arguments(new UpdateUserPasswordRequestDto(PASSWORD, PASSWORD, null), "confirmPassword"),
                arguments(new LoginRequestDto(null, PASSWORD), "email"),
                arguments(new LoginRequestDto("invalid", PASSWORD), "email"),
                arguments(new LoginRequestDto(EMAIL, null), "password"),
                arguments(new LoginRequestDto(EMAIL, " "), "password"),
                arguments(new PasswordRequestDto(null, null, PASSWORD), "titlePassword"),
                arguments(new PasswordRequestDto(" ", null, PASSWORD), "titlePassword"),
                arguments(new PasswordRequestDto("Title", null, null), "password"),
                arguments(new PasswordRequestDto("Title", null, " "), "password")
        );
    }

    @ParameterizedTest
    @MethodSource("validRequests")
    void acceptsValidRequestsAndTheDocumentedSizeBoundaries(Object request) {
        assertTrue(validator.validate(request).isEmpty());
    }

    static Stream<Object> validRequests() {
        return Stream.of(
                new UserRequestDto("AB", EMAIL, "A".repeat(8), "A".repeat(8)),
                new UserRequestDto("A".repeat(100), EMAIL, "A".repeat(32), "A".repeat(32)),
                new UpdateUserRequestDto("AB", EMAIL),
                new UpdateUserRequestDto("A".repeat(100), EMAIL),
                new UpdateUserPasswordRequestDto(PASSWORD, "A".repeat(8), "A".repeat(8)),
                new UpdateUserPasswordRequestDto(PASSWORD, "A".repeat(32), "A".repeat(32)),
                new LoginRequestDto(EMAIL, PASSWORD),
                new PasswordRequestDto("Title", null, "a"),
                new PasswordRequestDto("Title", "", PASSWORD)
        );
    }
}
