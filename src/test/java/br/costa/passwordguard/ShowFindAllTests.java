package br.costa.passwordguard;

import br.costa.passwordguard.entity.userenum.UserEnum;
import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ShowFindAllTests extends ApiTestSupport {

    private static final String SHOW = "/v1/passwords/show";

    @Test
    void showFindAllDecryptsOnlyTheAuthenticatedUsersEntries() throws Exception {
        var owner = saveUser("owner@example.test");
        var other = saveUser("other@example.test");
        var first = savePassword(owner, "Mail", "SyntheticA1!");
        var second = savePassword(owner, "Calendar", "SyntheticA2!");
        var third = savePassword(other, "Work", "SyntheticB!");
        String ciphertext = first.getPassword();

        mvc.perform(asUser(get(SHOW), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(first.getId(), second.getId())))
                .andExpect(jsonPath("$[*].password", containsInAnyOrder("SyntheticA1!", "SyntheticA2!")));

        mvc.perform(asUser(get(SHOW), other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(third.getId()))
                .andExpect(jsonPath("$[0].password").value("SyntheticB!"));

        assertNotEquals("SyntheticA1!", ciphertext);
        assertEquals(ciphertext, passwordRepository.findById(first.getId()).orElseThrow().getPassword());
    }

    @Test
    void showFindAllDoesNotExposeAnotherUsersPasswordsToAnAdministrator() throws Exception {
        var owner = saveUser("owner@example.test");
        var admin = saveUser("admin@example.test", UserEnum.ADMIN);
        savePassword(owner, "Private", "SyntheticPrivate!");

        mvc.perform(asUser(get(SHOW), admin))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void showFindAllRequiresAuthentication() throws Exception {
        mvc.perform(get(SHOW)).andExpect(status().isUnauthorized());
    }

    @Test
    void regularListingStillReturnsCiphertextAfterShowFindAll() throws Exception {
        var owner = saveUser("owner@example.test");
        var entry = savePassword(owner, "Mail", "SyntheticMail!");
        String ciphertext = entry.getPassword();
        assertNotEquals("SyntheticMail!", ciphertext);

        mvc.perform(asUser(get(SHOW), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").value("SyntheticMail!"));

        mvc.perform(asUser(get("/v1/passwords"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").value(ciphertext));
    }
}
