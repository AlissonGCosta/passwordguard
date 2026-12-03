package br.costa.passwordguard.config;

import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@Profile("dev")
public class H2SecurityConfig {

    @Bean
    public SecurityFilterChain devSecurityFilterChain(HttpSecurity http) throws Exception {
        var h2Console = PathRequest.toH2Console();

        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(h2Console).permitAll()
                        .requestMatchers(HttpMethod.POST).permitAll()
                        .anyRequest().permitAll())
                .csrf(csrf ->
                        csrf.ignoringRequestMatchers(h2Console)
                            .ignoringRequestMatchers("/v1/users/register"))
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
                .formLogin(Customizer.withDefaults())
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
