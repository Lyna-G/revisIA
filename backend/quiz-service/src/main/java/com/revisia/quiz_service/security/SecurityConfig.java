package com.revisia.quiz_service.security;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String secret;

    @Bean
    public JwtDecoder jwtDecoder() {
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // nécessaire pour le streaming (SSE) de l'explication
                .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                // actions réservées à l'enseignant
                .requestMatchers(HttpMethod.POST, "/api/quizzes/generate", "/api/quizzes/*/publish", "/api/quizzes/*/simulate").hasAuthority("SCOPE_TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/quizzes/**").hasAuthority("SCOPE_TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/quizzes/**").hasAuthority("SCOPE_TEACHER")
                .requestMatchers("/api/quizzes/mine").hasAuthority("SCOPE_TEACHER")
                .requestMatchers("/api/attempts/**").hasAuthority("SCOPE_STUDENT")
                .requestMatchers("/graphql").hasAuthority("SCOPE_TEACHER")
                // page de test GraphQL
                .requestMatchers("/graphiql/**").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
