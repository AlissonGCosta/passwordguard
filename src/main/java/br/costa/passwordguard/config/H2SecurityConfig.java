package br.costa.passwordguard.config;

import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@Profile("dev")
public class H2SecurityConfig {

    @Bean
    public SecurityFilterChain devSecurityFilterChain(
            HttpSecurity http, ApiSecurityErrorHandler errorHandler
    ) throws Exception {
        var h2Console = PathRequest.toH2Console();

        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(h2Console).permitAll()
                        .requestMatchers(HttpMethod.POST).permitAll()
                        .anyRequest().permitAll())
                .csrf(csrf ->
                        csrf.ignoringRequestMatchers(h2Console)
                            .ignoringRequestMatchers("/v1/users/register")
                                .ignoringRequestMatchers("/v1/passwords/**"))
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .formLogin(formLogin -> formLogin.failureHandler(errorHandler))
                .httpBasic(httpBasic -> httpBasic.authenticationEntryPoint(errorHandler));

        return http.build();
    }
}
