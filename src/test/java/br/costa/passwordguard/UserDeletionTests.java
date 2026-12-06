package br.costa.passwordguard;

import br.costa.passwordguard.entity.PasswordEntity;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.entity.userenum.UserEnum;
import br.costa.passwordguard.repository.PasswordRepository;
import br.costa.passwordguard.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:user-deletion-tests;DB_CLOSE_DELAY=-1")
class UserDeletionTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordRepository passwordRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        passwordRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void deletesOnlyTheRequestedUserAndReturnsNoContent() throws Exception {
        var user = saveUser("delete@example.invalid");
        var otherUser = saveUser("keep@example.invalid");

        mockMvc.perform(delete("/v1/users/{id}", user.getId()).with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertFalse(userRepository.existsById(user.getId()));
        assertTrue(userRepository.existsById(otherUser.getId()));
    }

    @Test
    void returnsNotFoundWhenUserDoesNotExist() throws Exception {
        mockMvc.perform(delete("/v1/users/{id}", Integer.MAX_VALUE).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsConflictAndPreservesUserAndLinkedPassword() throws Exception {
        var user = saveUser("with-vault@example.invalid");
        var password = passwordRepository.saveAndFlush(PasswordEntity.builder()
                .titlePassword("Synthetic test entry")
                .password("synthetic-test-ciphertext")
                .userEntity(user)
                .build());

        mockMvc.perform(delete("/v1/users/{id}", user.getId()).with(csrf()))
                .andExpect(status().isConflict());

        assertTrue(userRepository.existsById(user.getId()));
        assertTrue(passwordRepository.existsById(password.getId()));
    }

    @Test
    void rejectsDeletionWithoutCsrfTokenAndPreservesUser() throws Exception {
        var user = saveUser("csrf@example.invalid");

        mockMvc.perform(delete("/v1/users/{id}", user.getId()))
                .andExpect(status().isForbidden());

        assertTrue(userRepository.existsById(user.getId()));
    }

    private UserEntity saveUser(String email) {
        var now = Instant.now();
        return userRepository.saveAndFlush(UserEntity.builder()
                .fullName("Synthetic test user")
                .email(email)
                .password("synthetic-test-hash")
                .userRole(UserEnum.USER)
                .createdAt(now)
                .updatedAt(now)
                .build());
    }
}
