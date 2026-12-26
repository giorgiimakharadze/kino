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
    SecurityFilterChain filterChain(HttpSecurity http, JsonSecurityErrors errors) throws Exception {
        http
                // Pure REST API plus plain HTML forms: no CSRF tokens
                .csrf(csrf -> csrf.disable())
                // Same login as Customizer.withDefaults(), but wrong credentials also get the localized JSON 401
                .httpBasic(basic -> basic.authenticationEntryPoint(errors))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .logout(Customizer.withDefaults())
                // H2 console is rendered in frames
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // Reading movies and screenings is public
                        .requestMatchers(HttpMethod.GET, "/api/movies/**", "/api/screenings/**").permitAll()
                        // Everything else under /api (writes, all of /api/bookings) needs a login
                        .requestMatchers("/api/**").authenticated()
                        // Website: changing movies/screenings (and the forms for it) needs a login;
                        // browsing, booking and cancelling stay public
                        .requestMatchers(HttpMethod.POST, "/movies/**", "/screenings").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/movies/**").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/movies/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/movies/new", "/movies/*/edit", "/movies/*/screenings/new").authenticated()
                        // Raw database access: admins only
                        .requestMatchers("/h2-console/**").hasRole("ADMIN")
                        // Swagger UI, API docs and the rest of the website stay open
                        .anyRequest().permitAll());
        return http.build();
    }
}
