package com.kinoapp.kino;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Real security chain, real database users (admin/admin123, user/user123 from the seeder).
// Each test rolls back, so they do not see each other's data.
@SpringBootTest(properties = "app.seed=false")
@AutoConfigureMockMvc
@Transactional
class ApiSecurityTest {

    private static final String MOVIE = """
            {"title":"Test movie","description":"d","durationMinutes":100,"releaseDate":"2024-01-02"}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserDetailsService userDetailsService;

    // --- who may do what ---

    @Test
    void readingMoviesIsPublic() throws Exception {
        mvc.perform(get("/api/movies")).andExpect(status().isOk());
    }

    @Test
    void writingWithoutLoginIs401() throws Exception {
        mvc.perform(post("/api/movies").contentType(MediaType.APPLICATION_JSON).content(MOVIE))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        mvc.perform(post("/api/movies").with(httpBasic("admin", "wrong"))
                        .contentType(MediaType.APPLICATION_JSON).content(MOVIE))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bookingsNeedLogin() throws Exception {
        mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/bookings").with(httpBasic("user", "user123"))).andExpect(status().isOk());
    }

    @Test
    void websiteWritesNeedLoginButBrowsingDoesNot() throws Exception {
        mvc.perform(get("/movies")).andExpect(status().isOk());
        mvc.perform(post("/movies").param("title", "X")).andExpect(status().isUnauthorized());
        mvc.perform(post("/movies/1").param("_method", "delete")).andExpect(status().isUnauthorized());
        mvc.perform(get("/movies/new")).andExpect(status().isUnauthorized());
    }

    @Test
    void h2ConsoleIsAdminOnly() throws Exception {
        mvc.perform(get("/h2-console/")).andExpect(status().isUnauthorized());
        mvc.perform(get("/h2-console/").with(httpBasic("user", "user123"))).andExpect(status().isForbidden());
        // MockMvc has no H2 servlet (404), so only check that security lets the admin through
        int adminStatus = mvc.perform(get("/h2-console/").with(httpBasic("admin", "admin123")))
                .andReturn().getResponse().getStatus();
        assertTrue(adminStatus != 401 && adminStatus != 403);
    }

    @Test
    void passwordsAreStoredAsBcrypt() {
        assertTrue(userDetailsService.loadUserByUsername("admin").getPassword().startsWith("$2"));
    }

    // --- CRUD ---

    @Test
    void movieCrudWorks() throws Exception {
        String created = mvc.perform(post("/api/movies").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON).content(MOVIE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Test movie"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        mvc.perform(get("/api/movies/" + id)).andExpect(status().isOk());

        mvc.perform(put("/api/movies/" + id).with(httpBasic("user", "user123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Renamed\",\"durationMinutes\":90,\"releaseDate\":\"2024-01-02\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed"));

        mvc.perform(delete("/api/movies/" + id).with(httpBasic("admin", "admin123")))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/movies/" + id)).andExpect(status().isNotFound());
    }

    // --- JSON errors ---

    @Test
    void missingIdIsJson404() throws Exception {
        mvc.perform(get("/api/movies/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Movie not found"))
                .andExpect(jsonPath("$.path").value("/api/movies/999999"));
    }

    @Test
    void invalidBodyIs400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/movies").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\",\"durationMinutes\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"))
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").exists());
    }

    @Test
    void malformedJsonAndBadIdAre400() throws Exception {
        mvc.perform(post("/api/movies").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/movies/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void wrongContentTypeIs415NotA500() throws Exception {
        mvc.perform(post("/api/movies").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void businessRuleBreakIs409() throws Exception {
        int movieId = JsonPath.read(mvc.perform(post("/api/movies").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON).content(MOVIE))
                .andReturn().getResponse().getContentAsString(), "$.id");

        String start = LocalDateTime.now().plusDays(1).withNano(0).toString();
        int screeningId = JsonPath.read(mvc.perform(post("/api/screenings").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movieId\":" + movieId + ",\"startTime\":\"" + start
                                + "\",\"hall\":\"H1\",\"totalSeats\":2,\"price\":9.5}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        // 3 seats asked, 2 exist
        mvc.perform(post("/api/bookings").with(httpBasic("user", "user123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"screeningId\":" + screeningId
                                + ",\"customerName\":\"Ann\",\"customerEmail\":\"a@b.co\",\"seats\":3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Only 2 seat(s) left"));

        // a booked movie cannot be deleted
        mvc.perform(post("/api/bookings").with(httpBasic("user", "user123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"screeningId\":" + screeningId
                                + ",\"customerName\":\"Ann\",\"customerEmail\":\"a@b.co\",\"seats\":1}"))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/movies/" + movieId).with(httpBasic("admin", "admin123")))
                .andExpect(status().isConflict());
    }
}
