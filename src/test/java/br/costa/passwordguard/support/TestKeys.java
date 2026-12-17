package br.costa.passwordguard.support;

import org.springframework.test.context.DynamicPropertyRegistry;

import java.security.SecureRandom;
import java.util.Base64;

public final class TestKeys {

    private static final String VAULT_KEY = randomKey();
    private static final String JWT_KEY = randomKey();

    private TestKeys() {
    }

    public static String randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    public static void configure(DynamicPropertyRegistry registry, String databaseName, boolean h2Console) {
        registry.add("spring.datasource.url",
                () -> "jdbc:h2:mem:passwordguard-test-" + databaseName
                        + ";DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.open-in-view", () -> false);
        registry.add("spring.flyway.enabled", () -> false);
        registry.add("spring.h2.console.enabled", () -> h2Console);
        registry.add("VAULT_ENCRYPTION_KEY", () -> VAULT_KEY);
        registry.add("JWT_SIGNING_KEY", () -> JWT_KEY);
    }
}
