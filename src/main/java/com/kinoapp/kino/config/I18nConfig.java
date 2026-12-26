package com.kinoapp.kino.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

@Configuration
public class I18nConfig {

    public static final Locale GEORGIAN = Locale.forLanguageTag("ka");

    // The language comes from the Accept-Language header. Georgian is the default, and the
    // best supported language wins (e.g. "fr, en;q=0.8" gives English, "fr" alone gives Georgian).
    // The bean name must be "localeResolver" for Spring MVC to use it.
    @Bean
    LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setDefaultLocale(GEORGIAN);
        resolver.setSupportedLocales(List.of(GEORGIAN, Locale.ENGLISH));
        return resolver;
    }
}
