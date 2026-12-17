package br.costa.passwordguard.support;

import br.costa.passwordguard.PasswordguardApplication;
import br.costa.passwordguard.entity.PasswordEntity;
import br.costa.passwordguard.entity.UserEntity;
import br.costa.passwordguard.entity.userenum.UserEnum;
import br.costa.passwordguard.repository.PasswordRepository;
import br.costa.passwordguard.repository.UserRepository;
import br.costa.passwordguard.security.service.auth.JwtTokenService;
import br.costa.passwordguard.security.service.model.CustomUserDetails;
import br.costa.passwordguard.service.password.EncriptPass;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import javax.sql.DataSource;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@SpringBootTest(classes = PasswordguardApplication.class, properties = {
        "spring.main.banner-mode=off",
        "logging.level.root=WARN",
        "logging.level.org.hibernate.orm.jdbc.error=OFF"
})
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    protected static final String LOGIN_PASSWORD = "SyntheticPass123!";

    @Autowired protected UserRepository userRepository;
    @Autowired protected PasswordRepository passwordRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected EncriptPass encriptPass;
    @Autowired protected JwtTokenService jwtTokenService;
    @Autowired protected JwtEncoder jwtEncoder;
    @Autowired protected JwtDecoder jwtDecoder;
    @Autowired protected JsonMapper jsonMapper;
    @Autowired private WebApplicationContext context;
    @Autowired private DataSource dataSource;

    protected MockMvc mvc;

    @DynamicPropertySource
    static void isolatedTestProperties(DynamicPropertyRegistry registry) {
        TestKeys.configure(registry, "api", false);
    }

    @BeforeEach
    void initializeIsolatedDatabaseAndMvc() throws Exception {
        clearDatabase();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @AfterEach
    void cleanUpIsolatedDatabase() throws Exception {
        clearDatabase();
    }

    private void clearDatabase() throws Exception {
        try (var connection = dataSource.getConnection()) {
            if (!connection.getMetaData().getURL()
                    .startsWith("jdbc:h2:mem:passwordguard-test-")) {
                throw new IllegalStateException("Tests require their isolated in-memory H2 database.");
            }
        }
        passwordRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    protected UserEntity saveUser(String email) {
        return saveUser(email, UserEnum.USER);
    }

    protected UserEntity saveUser(String email, UserEnum role) {
        Instant now = Instant.now();
        return userRepository.saveAndFlush(UserEntity.builder()
                .fullName("Synthetic test user")
                .email(email)
                .password(passwordEncoder.encode(LOGIN_PASSWORD))
                .userRole(role)
                .createdAt(now)
                .updatedAt(now)
                .passwordEntity(new ArrayList<>())
                .build());
    }

    protected PasswordEntity savePassword(UserEntity owner, String title, String plaintext) {
        return passwordRepository.saveAndFlush(PasswordEntity.builder()
                .titlePassword(title)
                .observation("Synthetic test entry")
                .password(encriptPass.encript(plaintext))
                .userEntity(owner)
                .build());
    }

    protected String tokenFor(UserEntity user) {
        return jwtTokenService.generateToken(new CustomUserDetails(user)).getTokenValue();
    }

    protected String signedToken(String subject, String issuer, Instant issuedAt,
                                 Instant expiresAt, List<String> roles) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuer(issuer)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("roles", roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    protected MockHttpServletRequestBuilder asUser(MockHttpServletRequestBuilder request, UserEntity user) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(user));
    }

    protected String json(Object value) {
        return jsonMapper.writeValueAsString(value);
    }
}
