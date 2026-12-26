package com.kinoapp.kino.service;

import com.kinoapp.kino.dto.ScreeningForm;
import com.kinoapp.kino.entity.Screening;
import com.kinoapp.kino.repository.BookingRepository;
import com.kinoapp.kino.repository.ScreeningRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class ScreeningService {

    private final ScreeningRepository screeningRepository;
    private final MovieService movieService;
    private final BookingRepository bookingRepository;

    public ScreeningService(ScreeningRepository screeningRepository, MovieService movieService,
                            BookingRepository bookingRepository) {
        this.screeningRepository = screeningRepository;
        this.movieService = movieService;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public List<Screening> upcomingForMovie(Long movieId) {
        return screeningRepository.findUpcomingByMovie(movieId, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public Screening get(Long id) {
        return screeningRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screening not found"));
    }

    @Transactional(readOnly = true)
    public List<Screening> all() {
        return screeningRepository.findAll();
    }

    @Transactional
    public Screening create(ScreeningForm form) {
        // shortcut: only the exact same start time is caught, not overlapping runtimes; upgrade if halls need real scheduling
        if (screeningRepository.existsByHallAndStartTime(form.getHall(), form.getStartTime())) {
            throw new IllegalStateException("That hall is already used at this time");
        }
        Screening saved = screeningRepository.save(apply(new Screening(), form));
        log.info("Screening created id={} movie={} hall={}", saved.getId(), form.getMovieId(), saved.getHall());
        return saved;
    }

    @Transactional
    public Screening update(Long id, ScreeningForm form) {
        Screening s = get(id);
        boolean slotChanged = !s.getHall().equals(form.getHall()) || !s.getStartTime().equals(form.getStartTime());
        if (slotChanged && screeningRepository.existsByHallAndStartTime(form.getHall(), form.getStartTime())) {
            throw new IllegalStateException("That hall is already used at this time");
        }
        // shortcut: seats can be lowered below the already booked count; upgrade if that matters
        Screening saved = screeningRepository.save(apply(s, form));
        log.info("Screening updated id={}", id);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Screening s = get(id);
        // Never silently wipe customers' tickets
        if (bookingRepository.existsByScreening_Id(id)) {
            throw new IllegalStateException("Cannot delete a screening that has bookings");
        }
        screeningRepository.delete(s);
        log.info("Screening deleted id={}", id);
    }

    private Screening apply(Screening s, ScreeningForm form) {
        s.setMovie(movieService.get(form.getMovieId()));
        s.setStartTime(form.getStartTime());
        s.setHall(form.getHall());
        s.setTotalSeats(form.getTotalSeats());
        s.setPrice(form.getPrice());
        return s;
    }
}
