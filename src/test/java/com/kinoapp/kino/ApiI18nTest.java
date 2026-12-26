package com.kinoapp.kino;

import com.kinoapp.kino.config.JsonSecurityErrors;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The API answers in the language of the Accept-Language header (Georgian by default)
@SpringBootTest(properties = "app.seed=false")
@AutoConfigureMockMvc
class ApiI18nTest {

    private static final String EMPTY_MOVIE = "{\"title\":\"\",\"durationMinutes\":0}";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JsonSecurityErrors securityErrors;

    private MockHttpServletRequestBuilder createMovie(String body) {
        return post("/api/movies").with(httpBasic("admin", "admin123"))
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    // --- validation messages ---

    @Test
    void validationErrorsAreGeorgianByDefault() throws Exception {
        mvc.perform(createMovie(EMPTY_MOVIE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("სათაური სავალდებულოა"));
    }

    @Test
    void validationErrorsAreEnglishOnRequest() throws Exception {
        mvc.perform(createMovie(EMPTY_MOVIE).header("Accept-Language", "en"))
                .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"))
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").value("Duration must be at least 1 minute"));
    }

    @Test
    void unsupportedLanguageGetsGeorgian() throws Exception {
        mvc.perform(createMovie(EMPTY_MOVIE).header("Accept-Language", "fr"))
                .andExpect(jsonPath("$.fieldErrors.title").value("სათაური სავალდებულოა"));
    }

    @Test
    void limitsFromTheAnnotationAreFilledIntoTheMessage() throws Exception {
        String longTitle = "x".repeat(201);
        String body = "{\"title\":\"" + longTitle + "\",\"durationMinutes\":90,\"releaseDate\":\"2024-01-02\"}";
        mvc.perform(createMovie(body).header("Accept-Language", "en"))
                .andExpect(jsonPath("$.fieldErrors.title").value("Title must be at most 200 characters"));
        mvc.perform(createMovie(body))
                .andExpect(jsonPath("$.fieldErrors.title").value(containsString("200")));
    }

    // --- error messages from the services and handlers ---

    @Test
    void notFoundMessageAndStatusNameFollowTheLanguage() throws Exception {
        mvc.perform(get("/api/movies/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ვერ მოიძებნა"))
                .andExpect(jsonPath("$.message").value("ფილმი ვერ მოიძებნა"));
        mvc.perform(get("/api/movies/999999").header("Accept-Language", "en"))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Movie not found"));
    }

    @Test
    void messageWithAnArgumentIsFilledIn() throws Exception {
        // 3 seats asked, only 2 exist
        String start = java.time.LocalDateTime.now().plusDays(1).withNano(0).toString();
        int movie = com.jayway.jsonpath.JsonPath.read(mvc.perform(createMovie(
                "{\"title\":\"I18n\",\"durationMinutes\":90,\"releaseDate\":\"2024-01-02\"}"))
                .andReturn().getResponse().getContentAsString(), "$.id");
        int screening = com.jayway.jsonpath.JsonPath.read(mvc.perform(post("/api/screenings")
                        .with(httpBasic("admin", "admin123")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movieId\":" + movie + ",\"startTime\":\"" + start
                                + "\",\"hall\":\"I1\",\"totalSeats\":2,\"price\":9.5}"))
                .andReturn().getResponse().getContentAsString(), "$.id");
        String booking = "{\"screeningId\":" + screening
                + ",\"customerName\":\"A\",\"customerEmail\":\"a@b.co\",\"seats\":3}";
        mvc.perform(post("/api/bookings").with(httpBasic("user", "user123")).contentType(MediaType.APPLICATION_JSON)
                        .content(booking).header("Accept-Language", "en"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Only 2 seat(s) left"));
        mvc.perform(post("/api/bookings").with(httpBasic("user", "user123")).contentType(MediaType.APPLICATION_JSON)
                        .content(booking))
                .andExpect(jsonPath("$.message").value("დარჩენილია მხოლოდ 2 ადგილი"));
    }

    @Test
    void requestErrorsAreLocalized() throws Exception {
        mvc.perform(createMovie("{bad").header("Accept-Language", "en"))
                .andExpect(jsonPath("$.message").value("Malformed or unreadable JSON body"));
        mvc.perform(createMovie("{bad"))
                .andExpect(jsonPath("$.message").value("მოთხოვნის JSON არასწორია ან ვერ იკითხება"));
        mvc.perform(get("/api/movies/abc").header("Accept-Language", "en"))
                .andExpect(jsonPath("$.message").value("Parameter id has an invalid value"));
        mvc.perform(createMovie(EMPTY_MOVIE).header("Accept-Language", "en"))
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    // --- 401 and 403 come from Spring Security, not from the controller advice ---

    @Test
    void notLoggedInIsALocalizedJson401WithTheLoginPopupHeader() throws Exception {
        mvc.perform(get("/api/bookings"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Basic")))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("არ ხართ ავტორიზებული"))
                .andExpect(jsonPath("$.message").value("ავტორიზაცია აუცილებელია"))
                .andExpect(jsonPath("$.path").value("/api/bookings"));
        mvc.perform(get("/api/bookings").header("Accept-Language", "en"))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void wrongPasswordIsTheSameLocalizedJson401() throws Exception {
        mvc.perform(get("/api/bookings").with(httpBasic("admin", "nope")).header("Accept-Language", "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void notAllowedIsALocalizedJson403() throws Exception {
        // no API endpoint is role-protected yet, so call the 403 handler the way Spring Security does
        assertForbiddenBody("en", "Forbidden", "You do not have permission to do this");
        assertForbiddenBody(null, "წვდომა აკრძალულია", "ამ მოქმედების უფლება არ გაქვთ");
    }

    private void assertForbiddenBody(String language, String error, String message) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/anything");
        if (language != null) {
            request.addHeader("Accept-Language", language);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        securityErrors.handle(request, response, new AccessDeniedException("denied"));
        String body = response.getContentAsString(StandardCharsets.UTF_8);
        assertEquals(403, response.getStatus());
        assertTrue(body.contains("\"error\":\"" + error + "\""), body);
        assertTrue(body.contains("\"message\":\"" + message + "\""), body);
    }

    // --- Swagger ---

    @Test
    void swaggerDocumentsTheLanguageHeader() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/movies'].get.parameters[?(@.name=='Accept-Language')].in")
                        .value(org.hamcrest.Matchers.hasItem("header")));
    }

    @Test
    void tooLongEmailIsA400NotA409() throws Exception {
        // a valid address of 308 characters: @Email accepts it, the database column holds 255
        String b = "b".repeat(60);
        String email = "a".repeat(60) + "@" + b + "." + b + "." + b + "." + b + ".com";
        mvc.perform(post("/api/bookings").with(httpBasic("user", "user123"))
                        .header("Accept-Language", "en").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"screeningId\":1,\"customerName\":\"A\",\"customerEmail\":\"" + email
                                + "\",\"seats\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.customerEmail").value("Email must be at most 255 characters"));
    }

    @Test
    void tooLongHallNameIsA400NotA409() throws Exception {
        String start = java.time.LocalDateTime.now().plusDays(1).withNano(0).toString();
        mvc.perform(post("/api/screenings").with(httpBasic("admin", "admin123"))
                        .header("Accept-Language", "en").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movieId\":1,\"startTime\":\"" + start + "\",\"hall\":\"" + "h".repeat(256)
                                + "\",\"totalSeats\":5,\"price\":9.5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.hall").value("Hall name must be at most 255 characters"));
    }
}
