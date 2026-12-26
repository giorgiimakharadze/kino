package com.kinoapp.kino;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.MessageSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.LocaleResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Which language does a request get, and do the message files really load as UTF-8?
@SpringBootTest(properties = "app.seed=false")
class I18nConfigTest {

    private static final String GEORGIAN = "ვერ მოიძებნა";

    @Autowired
    private LocaleResolver localeResolver;
    @Autowired
    private MessageSource messageSource;

    private String notFoundFor(String acceptLanguage) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (acceptLanguage != null) {
            request.addHeader("Accept-Language", acceptLanguage);
        }
        return messageSource.getMessage("status.404", null, localeResolver.resolveLocale(request));
    }

    @Test
    void bothLanguageFilesHaveTheSameKeysAndPlaceholders() throws Exception {
        java.util.Properties ka = load("messages.properties");
        java.util.Properties en = load("messages_en.properties");
        assertEquals(new java.util.TreeSet<>(ka.stringPropertyNames()), new java.util.TreeSet<>(en.stringPropertyNames()));
        for (String key : ka.stringPropertyNames()) {
            assertEquals(placeholders(ka.getProperty(key)), placeholders(en.getProperty(key)), "placeholders of " + key);
        }
    }

    private static java.util.Properties load(String name) throws Exception {
        java.util.Properties p = new java.util.Properties();
        try (var in = new java.io.InputStreamReader(
                I18nConfigTest.class.getClassLoader().getResourceAsStream(name), java.nio.charset.StandardCharsets.UTF_8)) {
            p.load(in);
        }
        return p;
    }

    // {max}, {value}, {0} ... of one message, sorted
    private static java.util.List<String> placeholders(String text) {
        return java.util.regex.Pattern.compile("\\{[^}]+}").matcher(text).results()
                .map(java.util.regex.MatchResult::group).sorted().toList();
    }

    @Test
    void georgianIsTheDefault() {
        assertEquals(GEORGIAN, notFoundFor(null));
    }

    @Test
    void englishOnRequest() {
        assertEquals("Not Found", notFoundFor("en"));
        assertEquals("Not Found", notFoundFor("en-US,en;q=0.9"));
    }

    @Test
    void unsupportedLanguageFallsBackToGeorgian() {
        assertEquals(GEORGIAN, notFoundFor("fr"));
        assertEquals(GEORGIAN, notFoundFor("de-DE,de;q=0.9"));
    }

    @Test
    void bestSupportedLanguageWins() {
        // French first, but only English is available as the second choice
        assertEquals("Not Found", notFoundFor("fr-FR,fr;q=0.9,en;q=0.8"));
    }
}
