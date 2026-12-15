package com.kinoapp.kino.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// Adds the "Authorize" button (HTTP Basic) to Swagger UI
@Configuration
@OpenAPIDefinition(info = @Info(title = "Kino API", version = "1.0",
        description = "Movies, screenings and bookings. GET on movies/screenings is public; everything else needs HTTP Basic."))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {
}
