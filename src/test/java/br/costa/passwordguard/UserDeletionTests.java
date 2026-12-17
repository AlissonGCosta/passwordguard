package br.costa.passwordguard;

import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserDeletionTests extends ApiTestSupport {

    @Test
    void deletesOnlyTheRequestedUserAndReturnsNoContent() throws Exception {
        var user = saveUser("delete@example.test");
        var other = saveUser("keep@example.test");

        mvc.perform(asUser(delete("/v1/users/{id}", user.getId()), user))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertFalse(userRepository.existsById(user.getId()));
        assertTrue(userRepository.existsById(other.getId()));
    }

    @Test
    void returnsNotFoundWhenTheAccountInAStillValidTokenNoLongerExists() throws Exception {
        var user = saveUser("deleted-account@example.test");
        String token = tokenFor(user);
        userRepository.deleteById(user.getId());

        mvc.perform(delete("/v1/users/{id}", user.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void returnsConflictAndPreservesUserAndLinkedPassword() throws Exception {
        var user = saveUser("with-vault@example.test");
        var password = savePassword(user, "Synthetic entry", "SyntheticVaultValue");

        mvc.perform(asUser(delete("/v1/users/{id}", user.getId()), user))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USER_HAS_PASSWORDS"));

        assertTrue(userRepository.existsById(user.getId()));
        assertTrue(passwordRepository.existsById(password.getId()));
    }

    @Test
    void rejectsDeletionWithoutAuthenticationAndPreservesUser() throws Exception {
        var user = saveUser("anonymous-delete@example.test");

        mvc.perform(delete("/v1/users/{id}", user.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));

        assertTrue(userRepository.existsById(user.getId()));
    }
}
