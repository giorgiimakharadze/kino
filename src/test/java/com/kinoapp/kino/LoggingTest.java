package com.kinoapp.kino;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// Real requests, then look at what reached the log: useful entries yes, secrets no
@SpringBootTest(properties = "app.seed=false")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class LoggingTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void logsUsefulEntriesButNoSecrets(CapturedOutput output) throws Exception {
        // security: wrong password, and no login at all
        mvc.perform(get("/api/bookings").with(httpBasic("admin", "WRONG-PASSWORD-123")));
        mvc.perform(get("/api/bookings"));
        // exception flow
        mvc.perform(get("/api/movies/999999"));
        // CRUD flow with a good login, and a booking that carries personal data
        String movie = mvc.perform(post("/api/movies").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Log test\",\"durationMinutes\":90,\"releaseDate\":\"2024-01-02\"}"))
                .andReturn().getResponse().getContentAsString();
        int movieId = com.jayway.jsonpath.JsonPath.read(movie, "$.id");
        String start = java.time.LocalDateTime.now().plusDays(1).withNano(0).toString();
        String screening = mvc.perform(post("/api/screenings").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movieId\":" + movieId + ",\"startTime\":\"" + start
                                + "\",\"hall\":\"H1\",\"totalSeats\":5,\"price\":9.5}"))
                .andReturn().getResponse().getContentAsString();
        int screeningId = com.jayway.jsonpath.JsonPath.read(screening, "$.id");
        mvc.perform(post("/api/bookings").with(httpBasic("user", "user123"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"screeningId\":" + screeningId
                        + ",\"customerName\":\"Zaza Secretname\",\"customerEmail\":\"secret.person@example.com\",\"seats\":1}"));

        // useful entries are there
        assertTrue(output.getOut().contains("Login failed user=admin reason=BadCredentialsException"));
        assertTrue(output.getOut().contains("Access denied user=anonymousUser GET /api/bookings"));
        assertTrue(output.getOut().contains("GET /api/movies/999999 -> 404"));
        assertTrue(output.getOut().contains("Movie created id=" + movieId));
        assertTrue(output.getOut().contains("Booking created id="));

        // secrets are not: passwords, the Authorization header, customer name and email
        String log = output.getAll();
        assertFalse(log.contains("WRONG-PASSWORD-123"));
        assertFalse(log.contains("admin123"));
        assertFalse(log.contains("user123"));
        assertFalse(log.toLowerCase().contains("authorization"));
        assertFalse(log.contains("Secretname"));
        assertFalse(log.contains("secret.person@example.com"));
    }
}
