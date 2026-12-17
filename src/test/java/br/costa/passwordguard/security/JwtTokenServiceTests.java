package br.costa.passwordguard.security;

import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.entity.userenum.UserEnum;
import br.costa.passwordguard.security.service.auth.JwtTokenService;
import br.costa.passwordguard.security.service.config.JwtConfig;
import br.costa.passwordguard.security.service.model.CustomUserDetails;
import br.costa.passwordguard.support.TestKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenServiceTests {

    private JwtEncoder encoder;
    private JwtDecoder decoder;
    private JwtTokenService service;

    @BeforeEach
    void setUp() throws Exception {
        var configuration = new JwtConfig(TestKeys.randomKey());
        encoder = configuration.jwtEncoder();
        decoder = configuration.jwtDecoder();
        service = new JwtTokenService(encoder);
    }

    @Test
    void generatedTokenHasTheStableAccountIdRolesIssuerAndExpiration() {
        var user = UserEntity.builder().id(71).email("jwt@example.test")
                .password("synthetic-stored-hash").userRole(UserEnum.USER).build();

        Jwt jwt = decoder.decode(service.generateToken(new CustomUserDetails(user)).getTokenValue());

        assertEquals("71", jwt.getSubject());
        assertEquals("passwordguard", jwt.getClaimAsString("iss"));
        assertEquals(List.of("ROLE_USER"), jwt.getClaimAsStringList("roles"));
        assertEquals("HS256", jwt.getHeaders().get("alg").toString());
        assertEquals(900, Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()).getSeconds());
        assertFalse(jwt.getClaims().containsKey("password"));
        assertFalse(jwt.getClaims().containsKey("confirmPassword"));
        assertFalse(jwt.getClaims().containsKey("email"));
    }

    @Test
    void administratorAuthorityIsPreservedWithoutAddingAnotherRolePrefix() {
        var user = UserEntity.builder().id(72).email("jwt-admin@example.test")
                .password("synthetic-stored-hash").userRole(UserEnum.ADMIN).build();

        var jwt = decoder.decode(service.generateToken(new CustomUserDetails(user)).getTokenValue());
        assertEquals(List.of("ROLE_ADMIN"), jwt.getClaimAsStringList("roles"));
    }

    @Test
    void expiredTokenIsRejected() {
        Instant now = Instant.now();
        String token = signed("passwordguard", now.minusSeconds(900), now.minusSeconds(300));
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void tokenFromAnotherIssuerIsRejected() {
        Instant now = Instant.now();
        String token = signed("another-issuer", now, now.plusSeconds(900));
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void aDifferentSigningKeyIsRejected() throws Exception {
        Instant now = Instant.now();
        String token = signed("passwordguard", now, now.plusSeconds(900));
        JwtDecoder anotherDecoder = new JwtConfig(TestKeys.randomKey()).jwtDecoder();

        assertThrows(JwtException.class, () -> anotherDecoder.decode(token));
    }

    @Test
    void unsignedTokenCannotBypassSignatureValidation() {
        String header = base64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}");
        String payload = base64Url("{\"sub\":\"71\",\"iss\":\"passwordguard\",\"exp\":"
                + Instant.now().plusSeconds(900).getEpochSecond() + "}");
        String token = header + "." + payload + ".";
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 16, 31, 33})
    void signingConfigurationRejectsAnIncorrectKeyLength(int length) {
        String key = Base64.getEncoder().encodeToString(new byte[length]);
        assertThrows(Exception.class, () -> new JwtConfig(key));
    }

    @Test
    void signingConfigurationRejectsInvalidBase64() {
        assertThrows(IllegalArgumentException.class, () -> new JwtConfig("%%%"));
    }

    private String signed(String issuer, Instant issuedAt, Instant expiresAt) {
        var claims = JwtClaimsSet.builder().issuer(issuer).subject("71")
                .issuedAt(issuedAt).expiresAt(expiresAt).claim("roles", List.of("ROLE_USER")).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
