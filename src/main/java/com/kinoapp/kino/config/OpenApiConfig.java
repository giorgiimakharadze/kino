package com.kinoapp.kino.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

// Adds the "Authorize" button (HTTP Basic) to Swagger UI
@Configuration
@OpenAPIDefinition(info = @Info(title = "Kino API", version = "1.0",
        description = "Movies, screenings and bookings. GET on movies/screenings is public; everything else needs HTTP Basic. Send Accept-Language: ka or en for the language of messages."))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {

    // Every operation gets an Accept-Language dropdown, so both languages can be tried in Swagger UI
    @Bean
    OpenApiCustomizer languageHeader() {
        return openApi -> openApi.getPaths().values().forEach(path -> path.readOperations().forEach(op ->
                op.addParametersItem(new HeaderParameter().name("Accept-Language")
                        .description("Response language: ka (Georgian, default) or en (English)")
                        .schema(new StringSchema()._enum(List.of("ka", "en"))._default("ka")))));
    }
}
