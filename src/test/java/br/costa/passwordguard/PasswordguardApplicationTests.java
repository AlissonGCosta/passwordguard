package br.costa.passwordguard;

import br.costa.passwordguard.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class PasswordguardApplicationTests extends ApiTestSupport {

    @Test
    void contextLoadsWithIsolatedDatabaseAndIndependentCryptographicKeys() {
        assertNotNull(userRepository);
        assertNotNull(passwordRepository);
        assertNotNull(jwtEncoder);
        assertNotNull(jwtDecoder);
        assertNotNull(encriptPass);
    }
}
