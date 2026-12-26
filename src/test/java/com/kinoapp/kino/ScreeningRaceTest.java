package com.kinoapp.kino;

import com.kinoapp.kino.dto.ScreeningForm;
import com.kinoapp.kino.entity.Movie;
import com.kinoapp.kino.entity.Screening;
import com.kinoapp.kino.repository.MovieRepository;
import com.kinoapp.kino.repository.ScreeningRepository;
import com.kinoapp.kino.service.ScreeningService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Many threads create the same hall + time at the same instant: exactly one may win.
// Not @Transactional on purpose: every thread needs its own real transaction.
@SpringBootTest(properties = "app.seed=false")
class ScreeningRaceTest {

    private static final String HALL = "RaceHall";

    @Autowired
    private ScreeningService screeningService;
    @Autowired
    private ScreeningRepository screeningRepository;
    @Autowired
    private MovieRepository movieRepository;

    @Test
    void sameHallAndTimeFromManyThreadsIsStoredOnce() throws Exception {
        Movie movie = new Movie();
        movie.setTitle("Race movie");
        movieRepository.save(movie);
        ScreeningForm form = new ScreeningForm();
        form.setMovieId(movie.getId());
        form.setStartTime(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
        form.setHall(HALL);
        form.setTotalSeats(10);
        form.setPrice(BigDecimal.TEN);

        int threads = 30;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier startTogether = new CyclicBarrier(threads);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    startTogether.await();
                    try {
                        screeningService.create(form);
                        return true;
                    } catch (IllegalStateException hallTaken) {
                        return false;
                    }
                }));
            }
            long created = 0;
            for (Future<Boolean> r : results) {
                if (r.get()) created++;
            }
            long stored = screeningRepository.findAll().stream().filter(s -> HALL.equals(s.getHall())).count();
            assertEquals(1, created, "requests that were told 'created'");
            assertEquals(1, stored, "rows stored for that hall and time");
        } finally {
            pool.shutdownNow();
            List<Screening> mine = screeningRepository.findAll().stream().filter(s -> HALL.equals(s.getHall())).toList();
            screeningRepository.deleteAll(mine);
            movieRepository.delete(movie);
        }
    }
}
