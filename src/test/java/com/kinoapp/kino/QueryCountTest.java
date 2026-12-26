package com.kinoapp.kino;

import com.kinoapp.kino.entity.Genre;
import com.kinoapp.kino.entity.Movie;
import com.kinoapp.kino.entity.Screening;
import com.kinoapp.kino.repository.GenreRepository;
import com.kinoapp.kino.repository.MovieRepository;
import com.kinoapp.kino.repository.ScreeningRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The list endpoints must not run one extra query per row
@SpringBootTest(properties = "app.seed=false")
@AutoConfigureMockMvc
@Transactional
class QueryCountTest {

    private static final int ROWS = 30;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EntityManager em;
    @Autowired
    private MovieRepository movieRepository;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private ScreeningRepository screeningRepository;

    @BeforeEach
    void data() {
        Genre g1 = genreRepository.save(new Genre("QC one"));
        Genre g2 = genreRepository.save(new Genre("QC two"));
        for (int i = 0; i < ROWS; i++) {
            Movie m = new Movie();
            m.setTitle("Movie " + i);
            m.setGenres(Set.of(g1, g2));
            movieRepository.save(m);
            Screening s = new Screening();
            s.setMovie(m);
            s.setStartTime(LocalDateTime.now().plusDays(1).plusMinutes(i));
            s.setHall("QC hall");
            s.setTotalSeats(10);
            s.setPrice(BigDecimal.TEN);
            screeningRepository.save(s);
        }
    }

    private long statementsFor(String path) throws Exception {
        em.flush();
        em.clear(); // forget everything, so lazy loading has to hit the database again
        Statistics stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        stats.clear();
        mvc.perform(get(path)).andExpect(status().isOk());
        return stats.getPrepareStatementCount();
    }

    @Test
    void movieListDoesNotQueryPerMovie() throws Exception {
        long n = statementsFor("/api/movies");
        assertTrue(n <= 5, "SQL statements for " + ROWS + " movies: " + n);
    }

    @Test
    void screeningListDoesNotQueryPerScreening() throws Exception {
        long n = statementsFor("/api/screenings");
        assertTrue(n <= 5, "SQL statements for " + ROWS + " screenings: " + n);
    }
}
