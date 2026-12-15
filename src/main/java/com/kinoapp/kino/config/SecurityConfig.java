package com.kinoapp.kino.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // Pure REST API plus plain HTML forms: no CSRF tokens
                .csrf(csrf -> csrf.disable())
                .httpBasic(Customizer.withDefaults())
                .logout(Customizer.withDefaults())
                // H2 console is rendered in frames
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // Reading movies and screenings is public
                        .requestMatchers(HttpMethod.GET, "/api/movies/**", "/api/screenings/**").permitAll()
                        // Everything else under /api (writes, all of /api/bookings) needs a login
                        .requestMatchers("/api/**").authenticated()
                        // Swagger UI, API docs, H2 console and the Thymeleaf site stay open
                        .anyRequest().permitAll());
        return http.build();
    }
}
