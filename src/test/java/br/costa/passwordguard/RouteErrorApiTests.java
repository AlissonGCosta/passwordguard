package br.costa.passwordguard;

import br.costa.passwordguard.dto.request.user.UpdateUserRequestDto;
import br.costa.passwordguard.entity.userenum.UserEnum;
import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RouteErrorApiTests extends ApiTestSupport {

    @Test
    void authenticatedUnknownRouteReturnsAStandard404() throws Exception {
        var user = saveUser("unknown-route@example.test");

        mvc.perform(asUser(get("/v1/no-such-route"), user))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("ENDPOINT_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/v1/no-such-route"))
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void unsupportedMethodReturns405AndPreservesTheAllowHeader() throws Exception {
        var user = saveUser("wrong-method@example.test");

        mvc.perform(asUser(get("/v1/auth/login"), user))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(header().string("Allow", containsString("POST")));
    }

    @Test
    void invalidPathVariableReturns400InsteadOfAnInternalError() throws Exception {
        var admin = saveUser("invalid-id-admin@example.test", UserEnum.ADMIN);

        mvc.perform(asUser(get("/v1/users/not-a-number"), admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void missingPutBodyReturnsAStandard400() throws Exception {
        var user = saveUser("missing-update-body@example.test");

        mvc.perform(asUser(put("/v1/users"), user).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void validationDoesNotReturnRejectedSensitiveValues() throws Exception {
        var user = saveUser("redacted-validation@example.test");
        String rejectedValue = "synthetic-sensitive-value-over-maximum-length";
        var body = "{\"currentPassword\":\"" + rejectedValue + "\","
                + "\"newPassword\":\"" + rejectedValue + "\","
                + "\"confirmPassword\":\"" + rejectedValue + "\"}";

        mvc.perform(asUser(patch("/v1/users/password"), user)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[*].rejectedValue").isEmpty())
                .andExpect(content().string(not(containsString(rejectedValue))));
    }

    @Test
    void unsupportedRequestMediaTypeReturns415() throws Exception {
        var user = saveUser("wrong-media@example.test");

        mvc.perform(asUser(put("/v1/users"), user).contentType(MediaType.TEXT_PLAIN).content("synthetic"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void unsupportedResponseMediaTypeReturns406() throws Exception {
        var user = saveUser("wrong-accept@example.test");

        mvc.perform(asUser(get("/v1/passwords"), user).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.code").value("NOT_ACCEPTABLE"));
    }

    @Test
    void duplicateEmailErrorDoesNotExposeSqlOrTheStoredHash() throws Exception {
        var user = saveUser("safe-conflict@example.test");
        var other = saveUser("safe-conflict-other@example.test");

        mvc.perform(asUser(put("/v1/users"), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new UpdateUserRequestDto("Synthetic", other.getEmail()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(content().string(not(containsString(user.getPassword()))))
                .andExpect(content().string(not(containsString("INSERT INTO"))));
    }
}
