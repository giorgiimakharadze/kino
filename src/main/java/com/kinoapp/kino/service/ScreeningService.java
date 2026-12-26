package com.kinoapp.kino.service;

import com.kinoapp.kino.dto.ScreeningForm;
import com.kinoapp.kino.entity.Screening;
import com.kinoapp.kino.repository.BookingRepository;
import com.kinoapp.kino.repository.ScreeningRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
    private final Messages messages;

    public ScreeningService(ScreeningRepository screeningRepository, MovieService movieService,
                            BookingRepository bookingRepository, Messages messages) {
        this.messages = messages;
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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, messages.get("error.screening.notFound")));
    }

    @Transactional(readOnly = true)
    public List<Screening> all() {
        // shortcut: first 1000 only, no paging params; add them if there are ever more screenings
        return screeningRepository.findAll(PageRequest.of(0, 1000, Sort.by("startTime"))).getContent();
    }

    @Transactional
    public Screening create(ScreeningForm form) {
        // shortcut: only the exact same start time is caught, not overlapping runtimes; upgrade if halls need real scheduling
        if (screeningRepository.existsByHallAndStartTime(form.getHall(), form.getStartTime())) {
            throw new IllegalStateException(messages.get("error.screening.hallTaken"));
        }
        Screening saved = saveOrHallTaken(apply(new Screening(), form));
        log.info("Screening created id={} movie={} hall={}", saved.getId(), form.getMovieId(), saved.getHall());
        return saved;
    }

    @Transactional
    public Screening update(Long id, ScreeningForm form) {
        Screening s = get(id);
        boolean slotChanged = !s.getHall().equals(form.getHall()) || !s.getStartTime().equals(form.getStartTime());
        if (slotChanged && screeningRepository.existsByHallAndStartTime(form.getHall(), form.getStartTime())) {
            throw new IllegalStateException(messages.get("error.screening.hallTaken"));
        }
        // shortcut: seats can be lowered below the already booked count; upgrade if that matters
        Screening saved = saveOrHallTaken(apply(s, form));
        log.info("Screening updated id={}", id);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Screening s = get(id);
        // Never silently wipe customers' tickets
        if (bookingRepository.existsByScreening_Id(id)) {
            throw new IllegalStateException(messages.get("error.screening.hasBookings"));
        }
        screeningRepository.delete(s);
        log.info("Screening deleted id={}", id);
    }

    // The check above is fast but not race-proof; the unique constraint is. Flush now so a clash shows up here.
    private Screening saveOrHallTaken(Screening s) {
        try {
            return screeningRepository.saveAndFlush(s);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(messages.get("error.screening.hallTaken"));
        }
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
