package br.costa.passwordguard;

import br.costa.passwordguard.dto.request.PasswordRequestDto;
import br.costa.passwordguard.dto.response.PasswordResponseDto;
import br.costa.passwordguard.entity.userenum.UserEnum;
import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PasswordApiTests extends ApiTestSupport {

    @Test
    void createUsesTheJwtOwnerAndStoresReversibleCiphertext() throws Exception {
        var owner = saveUser("vault-owner@example.test");
        var other = saveUser("vault-other@example.test");
        var dto = new PasswordRequestDto("Mail", "Synthetic observation", "SyntheticVault123!");

        var result = mvc.perform(asUser(post("/v1/passwords/register"), owner)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.titlePassword").value(dto.titlePassword()))
                .andReturn();

        var response = jsonMapper.readValue(result.getResponse().getContentAsString(), PasswordResponseDto.class);
        var stored = passwordRepository.findById(response.id()).orElseThrow();
        assertEquals(owner.getId(), stored.getUserEntity().getId());
        assertNotEquals(other.getId(), stored.getUserEntity().getId());
        assertNotEquals(dto.password(), stored.getPassword());
        assertEquals(dto.password(), encriptPass.decrypt(stored.getPassword()));
    }

    @Test
    void ciphertextLongerThanTheOldVarcharLimitCanBeSaved() throws Exception {
        var user = saveUser("long-vault@example.test");
        String value = "Sensitive-unicode-\u00e1-".repeat(40);

        var result = mvc.perform(asUser(post("/v1/passwords/register"), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordRequestDto("Long entry", null, value))))
                .andExpect(status().isCreated())
                .andReturn();

        var response = jsonMapper.readValue(result.getResponse().getContentAsString(), PasswordResponseDto.class);
        var stored = passwordRepository.findById(response.id()).orElseThrow();
        assertTrue(stored.getPassword().length() > 255);
        assertEquals(value, encriptPass.decrypt(stored.getPassword()));
        assertNull(stored.getObservation());
    }

    @Test
    void listingReturnsOnlyTheAuthenticatedUsersEntries() throws Exception {
        var owner = saveUser("list-owner@example.test");
        var other = saveUser("list-other@example.test");
        var first = savePassword(owner, "First", "FirstSynthetic");
        var second = savePassword(owner, "Second", "SecondSynthetic");
        savePassword(other, "Other account entry", "OtherSynthetic");

        var result = mvc.perform(asUser(get("/v1/passwords"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn();

        var entries = jsonMapper.readValue(result.getResponse().getContentAsString(), PasswordResponseDto[].class);
        var ids = java.util.Arrays.stream(entries).map(PasswordResponseDto::id).toList();
        assertTrue(ids.contains(first.getId()));
        assertTrue(ids.contains(second.getId()));
    }

    @Test
    void emptyVaultReturnsAnEmptyArray() throws Exception {
        var user = saveUser("empty-vault@example.test");

        mvc.perform(asUser(get("/v1/passwords"), user))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void updateReencryptsTheValueAndPreservesItsOwner() throws Exception {
        var user = saveUser("update-vault@example.test");
        var password = savePassword(user, "Old title", "OldSyntheticValue");
        var dto = new PasswordRequestDto("Updated title", "Updated observation", "NewSyntheticValue");

        mvc.perform(asUser(put("/v1/passwords/{id}", password.getId()), user)
                        .contentType(MediaType.APPLICATION_JSON).content(json(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(password.getId()))
                .andExpect(jsonPath("$.titlePassword").value(dto.titlePassword()));

        var stored = passwordRepository.findById(password.getId()).orElseThrow();
        assertEquals(user.getId(), stored.getUserEntity().getId());
        assertEquals(dto.observation(), stored.getObservation());
        assertNotEquals(password.getPassword(), stored.getPassword());
        assertEquals(dto.password(), encriptPass.decrypt(stored.getPassword()));
    }

    @Test
    void anotherUsersPasswordCannotBeUpdated() throws Exception {
        var owner = saveUser("update-real-owner@example.test");
        var attacker = saveUser("update-other-user@example.test");
        var password = savePassword(owner, "Private entry", "OriginalSynthetic");

        mvc.perform(asUser(put("/v1/passwords/{id}", password.getId()), attacker)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordRequestDto("Changed", null, "ReplacementSynthetic"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        assertEquals(password.getPassword(), passwordRepository.findById(password.getId()).orElseThrow().getPassword());
    }

    @Test
    void evenAnAdministratorCannotReadAnotherUsersVault() throws Exception {
        var owner = saveUser("private-owner@example.test");
        var admin = saveUser("vault-admin@example.test", UserEnum.ADMIN);
        savePassword(owner, "Private", "PrivateSynthetic");

        mvc.perform(asUser(get("/v1/passwords"), admin))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void updateOfANonexistentPasswordReturnsNotFound() throws Exception {
        var user = saveUser("missing-password@example.test");

        mvc.perform(asUser(put("/v1/passwords/{id}", Integer.MAX_VALUE), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordRequestDto("Title", null, "SyntheticValue"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void deleteRemovesOnlyTheAuthenticatedUsersSelectedEntry() throws Exception {
        var user = saveUser("delete-vault@example.test");
        var other = saveUser("keep-vault@example.test");
        var target = savePassword(user, "Delete", "DeleteSynthetic");
        var untouched = savePassword(other, "Keep", "KeepSynthetic");

        mvc.perform(asUser(delete("/v1/passwords/{id}", target.getId()), user))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertFalse(passwordRepository.existsById(target.getId()));
        assertTrue(passwordRepository.existsById(untouched.getId()));
    }

    @Test
    void anotherUsersPasswordCannotBeDeleted() throws Exception {
        var owner = saveUser("delete-real-owner@example.test");
        var attacker = saveUser("delete-other-user@example.test");
        var password = savePassword(owner, "Private", "PrivateSynthetic");

        mvc.perform(asUser(delete("/v1/passwords/{id}", password.getId()), attacker))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        assertTrue(passwordRepository.existsById(password.getId()));
    }

    @Test
    void deleteOfANonexistentPasswordReturnsNotFound() throws Exception {
        var user = saveUser("missing-delete@example.test");

        mvc.perform(asUser(delete("/v1/passwords/{id}", Integer.MAX_VALUE), user))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void blankTitleAndPasswordReturnValidationErrorsWithoutInsertingAnything() throws Exception {
        var user = saveUser("invalid-vault@example.test");

        mvc.perform(asUser(post("/v1/passwords/register"), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordRequestDto(" ", null, ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        assertEquals(0, passwordRepository.count());
    }

    @Test
    void invalidUpdatePreservesTheStoredEntry() throws Exception {
        var user = saveUser("invalid-vault-update@example.test");
        var password = savePassword(user, "Original title", "OriginalSynthetic");

        mvc.perform(asUser(put("/v1/passwords/{id}", password.getId()), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordRequestDto("", null, " "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        assertEquals(password.getPassword(), passwordRepository.findById(password.getId()).orElseThrow().getPassword());
    }

    @Test
    void aDeletedAccountCannotCreateVaultEntriesWithItsOldToken() throws Exception {
        var user = saveUser("deleted-vault-owner@example.test");
        String token = tokenFor(user);
        userRepository.deleteById(user.getId());

        mvc.perform(post("/v1/passwords/register").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PasswordRequestDto("Title", null, "SyntheticValue"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        assertEquals(0, passwordRepository.count());
    }

    @Test
    void aDeletedAccountCannotListEntriesWithItsOldToken() throws Exception {
        var user = saveUser("deleted-list-owner@example.test");
        String token = tokenFor(user);
        userRepository.deleteById(user.getId());

        mvc.perform(get("/v1/passwords").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void oldCreationRouteCannotSelectAnotherAccountById() throws Exception {
        var user = saveUser("old-route-caller@example.test");
        var other = saveUser("old-route-target@example.test");

        mvc.perform(asUser(post("/v1/passwords/register/{id}", other.getId()), user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("titlePassword", "Title", "password", "SyntheticValue"))))
                .andExpect(status().isNotFound());

        assertEquals(0, passwordRepository.count());
    }
}
