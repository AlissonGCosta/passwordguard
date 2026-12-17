package br.costa.passwordguard.exception;

import br.costa.passwordguard.dto.response.ValidationError;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleResourceNotFound(
            ResourceNotFoundException exception, WebRequest request
    ) {
        return respond(HttpStatus.NOT_FOUND, exception.getMessage(), "RESOURCE_NOT_FOUND", request);
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<Object> handleEmailAlreadyExists(
            EmailAlreadyExistsException exception, WebRequest request
    ) {
        return respond(HttpStatus.CONFLICT, exception.getMessage(), "EMAIL_ALREADY_EXISTS", request);
    }

    @ExceptionHandler(PasswordMismatchException.class)
    public ResponseEntity<Object> handlePasswordMismatch(
            PasswordMismatchException exception, WebRequest request
    ) {
        return respond(HttpStatus.BAD_REQUEST, exception.getMessage(), "PASSWORDS_DO_NOT_MATCH", request);
    }

    @ExceptionHandler(PasswordTooLongException.class)
    public ResponseEntity<Object> handlePasswordTooLong(
            PasswordTooLongException exception, WebRequest request
    ) {
        return respond(HttpStatus.BAD_REQUEST, exception.getMessage(), "PASSWORD_TOO_LONG", request);
    }

    @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ResponseEntity<Object> handleInvalidCurrentPassword(
            InvalidCurrentPasswordException exception, WebRequest request
    ) {
        return respond(HttpStatus.BAD_REQUEST, exception.getMessage(), "INVALID_CURRENT_PASSWORD", request);
    }

    @ExceptionHandler(UserHasPasswordsException.class)
    public ResponseEntity<Object> handleUserHasPasswords(
            UserHasPasswordsException exception, WebRequest request
    ) {
        return respond(HttpStatus.CONFLICT, exception.getMessage(), "USER_HAS_PASSWORDS", request);
    }

    @ExceptionHandler(VaultCryptographyException.class)
    public ResponseEntity<Object> handleVaultCryptography(
            VaultCryptographyException exception, WebRequest request
    ) {
        logInternalFailure(exception, request);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to process vault data.", "VAULT_CRYPTO_ERROR", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrity(
            DataIntegrityViolationException exception, WebRequest request
    ) {
        if (hasSqlState(exception, "23505", "23503", "23506")) {
            return respond(HttpStatus.CONFLICT,
                    "The operation conflicts with existing or linked records.", "DATA_CONFLICT", request);
        }
        return handleUnexpectedException(exception, request);
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    public ResponseEntity<Object> handleDatabaseUnavailable(Exception exception, WebRequest request) {
        logInternalFailure(exception, request);
        return respond(HttpStatus.SERVICE_UNAVAILABLE,
                "Database is temporarily unavailable. Please try again later.", "DATABASE_UNAVAILABLE", request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> handleConstraintViolation(
            ConstraintViolationException exception, WebRequest request
    ) {
        for (var violation : exception.getConstraintViolations()) {
            for (var node : violation.getPropertyPath()) {
                if (node.getKind() == ElementKind.RETURN_VALUE) {
                    return handleUnexpectedException(exception, request);
                }
            }
        }
        List<ValidationError> errors = exception.getConstraintViolations().stream()
                .map(violation -> new ValidationError(
                        violation.getPropertyPath().toString(), violation.getMessage()))
                .toList();
        return validationResponse(exception, new HttpHeaders(), request, errors);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(AccessDeniedException exception, WebRequest request) {
        boolean csrf = exception instanceof CsrfException;
        return respond(HttpStatus.FORBIDDEN,
                csrf ? "A valid CSRF token is required." : "You do not have permission to perform this action.",
                csrf ? "CSRF_INVALID" : "ACCESS_DENIED", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleAuthentication(
            AuthenticationException exception, WebRequest request
    ) {
        var problem = ApiErrorFactory.create(HttpStatus.UNAUTHORIZED,
                "Invalid authentication credentials.", "INVALID_CREDENTIALS", path(request));
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer realm=\"passwordguard\"")
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception exception, WebRequest request) {
        if (hasSqlStatePrefix(exception, "08")) {
            return handleDatabaseUnavailable(exception, request);
        }
        logInternalFailure(exception, request);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred.", "INTERNAL_ERROR", request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request
    ) {
        List<ValidationError> errors = exception.getBindingResult().getAllErrors().stream()
                .map(error -> new ValidationError(
                        error instanceof FieldError fieldError ? fieldError.getField() : "request",
                        error instanceof FieldError fieldError && fieldError.isBindingFailure()
                                ? "Invalid value." : validationMessage(error.getDefaultMessage())))
                .toList();
        return validationResponse(exception, headers, request, errors);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request
    ) {
        if (exception.isForReturnValue()) {
            logInternalFailure(exception, request);
            return handleExceptionInternal(exception, null, headers, status, request);
        }
        List<ValidationError> errors = new ArrayList<>();
        for (var result : exception.getParameterValidationResults()) {
            String parameterName = result.getMethodParameter().getParameterName();
            for (var error : result.getResolvableErrors()) {
                errors.add(new ValidationError(
                        error instanceof FieldError fieldError
                                ? fieldError.getField()
                                : parameterName != null ? parameterName : "request",
                        error instanceof FieldError fieldError && fieldError.isBindingFailure()
                                ? "Invalid value." : validationMessage(error.getDefaultMessage())));
            }
        }
        for (var error : exception.getCrossParameterValidationResults()) {
            errors.add(new ValidationError("request", validationMessage(error.getDefaultMessage())));
        }
        return validationResponse(exception, headers, request, errors);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request
    ) {
        ProblemDetail problem;
        if (body instanceof ProblemDetail existing && existing.getProperties() != null
                && existing.getProperties().containsKey("code")) {
            problem = existing;
            problem.setProperty("path", path(request));
        } else {
            problem = httpProblem(status, request);
        }
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.putAll(headers);
        responseHeaders.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return super.handleExceptionInternal(exception, problem, responseHeaders, status, request);
    }

    private ResponseEntity<Object> validationResponse(
            Exception exception, HttpHeaders headers, WebRequest request, List<ValidationError> errors
    ) {
        var problem = ApiErrorFactory.create(HttpStatus.BAD_REQUEST,
                "Request validation failed.", "VALIDATION_ERROR", path(request));
        problem.setProperty("errors", errors);
        return handleExceptionInternal(exception, problem, headers, HttpStatus.BAD_REQUEST, request);
    }

    private ResponseEntity<Object> respond(
            HttpStatus status, String detail, String code, WebRequest request
    ) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(ApiErrorFactory.create(status, detail, code, path(request)));
    }

    private ProblemDetail httpProblem(HttpStatusCode status, WebRequest request) {
        return switch (status.value()) {
            case 400 -> ApiErrorFactory.create(status,
                    "Request body or parameters are invalid.", "INVALID_REQUEST", path(request));
            case 401 -> ApiErrorFactory.create(status,
                    "Authentication is required.", "AUTHENTICATION_REQUIRED", path(request));
            case 403 -> ApiErrorFactory.create(status,
                    "You do not have permission to perform this action.", "ACCESS_DENIED", path(request));
            case 404 -> ApiErrorFactory.create(status,
                    "The requested endpoint was not found.", "ENDPOINT_NOT_FOUND", path(request));
            case 405 -> ApiErrorFactory.create(status,
                    "HTTP method is not supported for this endpoint.", "METHOD_NOT_ALLOWED", path(request));
            case 406 -> ApiErrorFactory.create(status,
                    "The requested response format is not supported.", "NOT_ACCEPTABLE", path(request));
            case 415 -> ApiErrorFactory.create(status,
                    "Request content type is not supported.", "UNSUPPORTED_MEDIA_TYPE", path(request));
            default -> ApiErrorFactory.create(status,
                    status.is5xxServerError() ? "An unexpected error occurred." : "The request was rejected.",
                    status.is5xxServerError() ? "INTERNAL_ERROR" : "REQUEST_REJECTED", path(request));
        };
    }

    private String path(WebRequest request) {
        return request instanceof ServletWebRequest servletRequest
                ? servletRequest.getRequest().getRequestURI() : "";
    }

    private String validationMessage(String message) {
        return message == null ? "Invalid value." : message;
    }

    private boolean hasSqlState(Throwable exception, String... states) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException) {
                for (String state : states) {
                    if (state.equals(sqlException.getSQLState())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean hasSqlStatePrefix(Throwable exception, String prefix) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && sqlException.getSQLState() != null
                    && sqlException.getSQLState().startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    // Do not log exception messages, request bodies or rejected values: they can contain secrets.
    private void logInternalFailure(Exception exception, WebRequest request) {
        String location = exception.getStackTrace().length > 0
                ? exception.getStackTrace()[0].toString() : "unknown";
        log.error("Request failed at {} with {} ({})",
                path(request), exception.getClass().getSimpleName(), location);
    }
}
