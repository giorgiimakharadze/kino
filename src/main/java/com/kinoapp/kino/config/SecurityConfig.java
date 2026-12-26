package com.kinoapp.kino.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

// Two chains: the REST API (stateless, HTTP Basic, JSON errors) and the website (login form in a modal, session).
@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http, JsonSecurityErrors errors) throws Exception {
        http
                .securityMatcher("/api/**")
                // Pure REST API: stateless, so no CSRF tokens
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Wrong credentials and missing login both get the localized JSON 401
                .httpBasic(basic -> basic.authenticationEntryPoint(errors))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .authorizeHttpRequests(auth -> auth
                        // Reading movies and screenings is public
                        .requestMatchers(HttpMethod.GET, "/api/movies/**", "/api/screenings/**").permitAll()
                        // Everything else (writes, all of /api/bookings) needs a login
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain webChain(HttpSecurity http) throws Exception {
        http
                // The session cookie is SameSite=Lax (application.properties), so other sites cannot post with it
                .csrf(csrf -> csrf.disable())
                // The login form lives in the header modal: /login only sends the browser to /movies?login
                .formLogin(form -> form.loginPage("/login").failureUrl("/movies?login&error")
                        .defaultSuccessUrl("/movies").permitAll())
                .logout(Customizer.withDefaults())
                // H2 console is rendered in frames
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // Changing movies/screenings (and the forms for it) needs a login;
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
