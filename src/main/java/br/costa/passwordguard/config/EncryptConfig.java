package br.costa.passwordguard.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
public class EncryptConfig {

    @Bean
    public SecretKey vaultSecretKey(
            @Value("${VAULT_ENCRYPTION_KEY}") String encodedKey
    ) {
        byte [] keyBytes = Base64.getDecoder().decode(encodedKey);

        if(keyBytes.length != 32){
            throw new IllegalArgumentException("Vault encrytpion key must contain 32 bytes");
        }

        return new SecretKeySpec(keyBytes, "AES");
    }
}
