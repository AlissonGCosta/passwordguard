package br.costa.passwordguard.exception;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.context.request.ServletWebRequest;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final ServletWebRequest request =
            new ServletWebRequest(new MockHttpServletRequest("POST", "/v1/test"));

    @ParameterizedTest
    @ValueSource(strings = {"23505", "23503", "23506"})
    void recognizedSqlConflictsReturn409WithoutDatabaseDetails(String sqlState) {
        var sql = new SQLException("Synthetic private database details", sqlState);
        var exception = new DataIntegrityViolationException("Synthetic wrapper", new RuntimeException(sql));

        var result = handler.handleDataIntegrity(exception, request);

        assertProblem(result, HttpStatus.CONFLICT, "DATA_CONFLICT");
        assertFalse(((ProblemDetail) result.getBody()).getDetail().contains("private database"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"23502", "22001", "ZZZZZ"})
    void unexpectedDatabaseFailuresRemainGenericInternalErrors(String sqlState) {
        var exception = new DataIntegrityViolationException("Synthetic wrapper",
                new SQLException("Synthetic private database details", sqlState));

        var result = handler.handleDataIntegrity(exception, request);

        assertProblem(result, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");
        assertEquals("An unexpected error occurred.", ((ProblemDetail) result.getBody()).getDetail());
    }

    @ParameterizedTest
    @ValueSource(strings = {"08001", "08003", "08006"})
    void connectionSqlStateFamilyReturns503ThroughNestedCauses(String sqlState) {
        var exception = new RuntimeException(new IllegalStateException(
                new SQLException("Synthetic connection failure", sqlState)));

        assertProblem(handler.handleUnexpectedException(exception, request),
                HttpStatus.SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE");
    }

    @Test
    void resourceFailureReturns503() {
        assertProblem(handler.handleDatabaseUnavailable(
                        new DataAccessResourceFailureException("Synthetic failure"), request),
                HttpStatus.SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE");
    }

    @Test
    void transactionCreationFailureReturns503() {
        assertProblem(handler.handleDatabaseUnavailable(
                        new CannotCreateTransactionException("Synthetic failure"), request),
                HttpStatus.SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE");
    }

    @Test
    void cryptographicFailureReturnsAGeneric500WithoutItsCauseMessage() {
        var result = handler.handleVaultCryptography(
                new VaultCryptographyException(new IllegalArgumentException("Synthetic private data")), request);

        assertProblem(result, HttpStatus.INTERNAL_SERVER_ERROR, "VAULT_CRYPTO_ERROR");
        assertEquals("Unable to process vault data.", ((ProblemDetail) result.getBody()).getDetail());
    }

    @Test
    void internalFailuresAreLoggedWithoutExceptionMessagesOrPayloads() {
        Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        Level previousLevel = logger.getLevel();
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        logger.setLevel(Level.ERROR);

        try {
            String sensitive = "SYNTHETIC_SENSITIVE_CONTENT";
            var response = handler.handleUnexpectedException(new IllegalStateException(sensitive), request);

            assertProblem(response, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");
            assertFalse(appender.list.isEmpty());
            assertTrue(appender.list.stream()
                    .noneMatch(event -> event.getFormattedMessage().contains(sensitive)));
            assertTrue(appender.list.stream().allMatch(event -> event.getThrowableProxy() == null));
            assertFalse(((ProblemDetail) response.getBody()).getDetail().contains(sensitive));
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
            appender.stop();
        }
    }

    private void assertProblem(ResponseEntity<Object> response, HttpStatus status, String code) {
        assertEquals(status, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, response.getHeaders().getContentType());
        assertInstanceOf(ProblemDetail.class, response.getBody());
        ProblemDetail body = (ProblemDetail) response.getBody();
        assertEquals(status.value(), body.getStatus());
        assertEquals(code, body.getProperties().get("code"));
        assertEquals("/v1/test", body.getProperties().get("path"));
    }
}
