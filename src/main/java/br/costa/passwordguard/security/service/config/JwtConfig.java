package br.costa.passwordguard.security.service.config;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig  {

    private final SecretKey signingKey;

    public JwtConfig(@Value("${JWT_SIGNING_KEY}") String encodeKey) throws IllegalAccessException {
        byte[] keyBytes = Base64.getDecoder().decode(encodeKey);

        if(keyBytes.length != 32){
            throw new IllegalAccessException("JWT siging key must contain exactly 32 bytes");
        }

        this.signingKey = new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(){
        return NimbusJwtEncoder.withSecretKey(signingKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }


    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(signingKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer("passwordguard")
        );

        return decoder;
    }

}
