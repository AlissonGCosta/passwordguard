package br.costa.passwordguard.service.password;

import br.costa.passwordguard.config.EncryptConfig;
import br.costa.passwordguard.exception.VaultCryptographyException;
import br.costa.passwordguard.support.TestKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class EncriptPassTests {

    private EncriptPass cryptography;

    @BeforeEach
    void setUp() {
        cryptography = new EncriptPass(new EncryptConfig().vaultSecretKey(TestKeys.randomKey()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SyntheticValue123!", "Senha-com-acentos-\u00e1\u00e9\u00e7-\u6f22\u5b57", "", "   "})
    void decryptRestoresTheExactOriginalValue(String original) {
        String encrypted = cryptography.encript(original);
        assertNotEquals(original, encrypted);
        assertEquals(original, cryptography.decrypt(encrypted));
    }

    @Test
    void encryptingTheSameValueUsesDifferentIvs() {
        String first = cryptography.encript("SameSyntheticValue");
        String second = cryptography.encript("SameSyntheticValue");

        assertNotEquals(first, second);
        assertEquals("SameSyntheticValue", cryptography.decrypt(first));
        assertEquals("SameSyntheticValue", cryptography.decrypt(second));
    }

    @Test
    void payloadContainsTheIvCiphertextAndAuthenticationTag() {
        String original = "Synthetic-\u00e1-\u6f22";
        byte[] payload = Base64.getDecoder().decode(cryptography.encript(original));
        assertEquals(12 + original.getBytes(StandardCharsets.UTF_8).length + 16, payload.length);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 13, -1})
    void changingTheIvCiphertextOrTagIsRejected(int position) {
        byte[] payload = Base64.getDecoder().decode(cryptography.encript("SyntheticTamperValue"));
        int index = position < 0 ? payload.length - 1 : position;
        payload[index] ^= 1;

        assertThrows(VaultCryptographyException.class,
                () -> cryptography.decrypt(Base64.getEncoder().encodeToString(payload)));
    }

    @Test
    void anotherKeyCannotDecryptThePayload() {
        var another = new EncriptPass(new EncryptConfig().vaultSecretKey(TestKeys.randomKey()));
        String encrypted = cryptography.encript("DifferentKeySyntheticValue");

        assertThrows(VaultCryptographyException.class, () -> another.decrypt(encrypted));
    }

    @ParameterizedTest
    @ValueSource(strings = {"%%%", "not-valid-base64!", "a"})
    void invalidBase64IsWrappedInTheCryptographyException(String malformed) {
        assertThrows(VaultCryptographyException.class, () -> cryptography.decrypt(malformed));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 12, 27})
    void truncatedPayloadsAreRejected(int length) {
        String malformed = Base64.getEncoder().encodeToString(new byte[length]);
        assertThrows(VaultCryptographyException.class, () -> cryptography.decrypt(malformed));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 16, 24, 31, 33})
    void vaultConfigurationRejectsKeysOutsideTheConfigured256BitLength(int length) {
        String encoded = Base64.getEncoder().encodeToString(new byte[length]);
        assertThrows(IllegalArgumentException.class, () -> new EncryptConfig().vaultSecretKey(encoded));
    }
}
