package br.costa.passwordguard.config;

import br.costa.passwordguard.exception.ApiErrorFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class ApiSecurityErrorHandler implements
        AuthenticationEntryPoint, AccessDeniedHandler, AuthenticationFailureHandler {

    private final JsonMapper jsonMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        if(response.isCommitted()){
            return;
        }

        var entreyPoint = new BearerTokenAuthenticationEntryPoint();
        entreyPoint.setRealmName("passwordguard");
        entreyPoint.commence(request, response, exception);

        HttpStatus status = HttpStatus.valueOf(response.getStatus());

        if(status == HttpStatus.BAD_REQUEST){
            writeProblem(request, response, status, "Authentication request is malformed.", "INVALID_AUTHENTICATION_REQUEST");
        } else if (exception instanceof InsufficientAuthenticationException) {
        writeProblem(request, response, status,
                "Authentication is required.",
                "AUTHENTICATION_REQUIRED");
        } else {
        writeProblem(request, response, status,
                "Invalid authentication credentials.",
                "INVALID_CREDENTIALS");
    }

    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException {
        if (exception instanceof CsrfException) {
            writeProblem(request, response, HttpStatus.FORBIDDEN,
                    "A valid CSRF token is required.", "CSRF_INVALID");
        } else {
            writeProblem(request, response, HttpStatus.FORBIDDEN,
                    "You do not have permission to perform this action.", "ACCESS_DENIED");
        }
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer realm=\"passwordguard\"");
        writeProblem(request, response, HttpStatus.UNAUTHORIZED,
                "Invalid authentication credentials.", "INVALID_CREDENTIALS");
    }

    private void writeProblem(HttpServletRequest request, HttpServletResponse response,
                              HttpStatus status, String detail, String code) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        var problem = ApiErrorFactory.create(status, detail, code, request.getRequestURI());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        jsonMapper.writeValue(response.getOutputStream(), ApiErrorFactory.toMap(problem));
    }
}
