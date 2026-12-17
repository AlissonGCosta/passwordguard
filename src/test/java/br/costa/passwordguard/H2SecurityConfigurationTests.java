package br.costa.passwordguard;

import br.costa.passwordguard.support.TestKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.util.ServletRequestPathUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = PasswordguardApplication.class, properties = {
        "spring.main.banner-mode=off", "logging.level.root=WARN"
})
@ActiveProfiles("dev")
class H2SecurityConfigurationTests {

    @Autowired private List<SecurityFilterChain> chains;
    @Autowired private WebApplicationContext context;
    private MockMvc mvc;

    @DynamicPropertySource
    static void isolatedDevelopmentProperties(DynamicPropertyRegistry registry) {
        TestKeys.configure(registry, "dev-security", true);
    }

    @BeforeEach
    void prepareMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void developmentHasAConsoleChainBeforeTheJwtApiChain() {
        assertEquals(2, chains.size());
        assertTrue(chains.get(0).getFilters().stream()
                .noneMatch(BearerTokenAuthenticationFilter.class::isInstance));
        assertTrue(chains.get(1).getFilters().stream()
                .anyMatch(BearerTokenAuthenticationFilter.class::isInstance));
    }

    @Test
    void consoleChainMatchesOnlyTheConsoleAndDoesNotBypassApiSecurity() {
        assertTrue(chains.get(0).matches(request("/h2-console/")));
        assertFalse(chains.get(0).matches(request("/v1/passwords")));
        assertTrue(chains.get(1).matches(request("/v1/passwords")));
    }

    @Test
    void consoleRequestsUseSameOriginFramesWithoutRequiringAJwt() throws Exception {
        // MockMvc invokes DispatcherServlet, not the separate H2 console servlet.
        // A MVC 404 here proves that security allowed dispatch; it does not test the console UI.
        mvc.perform(get("/h2-console/"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"));
    }

    private MockHttpServletRequest request(String path) {
        var request = new MockHttpServletRequest(context.getServletContext(), "GET", path);
        request.setServletPath(path);
        ServletRequestPathUtils.parseAndCache(request);
        return request;
    }
}
