package com.kinoapp.kino.service;

import com.kinoapp.kino.dto.MovieForm;
import com.kinoapp.kino.entity.Genre;
import com.kinoapp.kino.entity.Movie;
import com.kinoapp.kino.repository.BookingRepository;
import com.kinoapp.kino.repository.GenreRepository;
import com.kinoapp.kino.repository.MovieRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final GenreRepository genreRepository;
    private final BookingRepository bookingRepository;
    private final FileStorageService fileStorage;
    private final Messages messages;

    public MovieService(MovieRepository movieRepository, GenreRepository genreRepository,
                        BookingRepository bookingRepository, FileStorageService fileStorage, Messages messages) {
        this.messages = messages;
        this.movieRepository = movieRepository;
        this.genreRepository = genreRepository;
        this.bookingRepository = bookingRepository;
        this.fileStorage = fileStorage;
    }

    // Paged and sorted list. optional title search and genre filter
    @Transactional(readOnly = true)
    public Page<Movie> search(String title, String genre, Pageable pageable) {
        String t = title == null ? "" : title;
        if (genre == null || genre.isBlank()) {
            return movieRepository.findByTitleContainingIgnoreCase(t, pageable);
        }
        return movieRepository.findByGenres_NameAndTitleContainingIgnoreCase(genre, t, pageable);
    }

    @Transactional(readOnly = true)
    public Movie get(Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, messages.get("error.movie.notFound")));
    }

    @Transactional(readOnly = true)
    public List<Genre> allGenres() {
        return genreRepository.findAll();
    }

    @Transactional
    public Movie create(MovieForm form) {
        Movie movie = new Movie();
        apply(movie, form);
        Movie saved = movieRepository.save(movie);
        log.info("Movie created id={} title=\"{}\"", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional
    public Movie update(Long id, MovieForm form) {
        Movie movie = get(id);
        apply(movie, form);
        Movie saved = movieRepository.save(movie);
        log.info("Movie updated id={}", id);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Movie movie = get(id);
        // Never silently wipe customers' tickets
        if (bookingRepository.existsByScreening_Movie_Id(id)) {
            throw new IllegalStateException(messages.get("error.movie.hasBookings"));
        }
        movieRepository.delete(movie);
        fileStorage.delete(movie.getPosterPath());
        log.info("Movie deleted id={}", id);
    }

    // Copies form values onto the entity
    private void apply(Movie movie, MovieForm form) {
        movie.setTitle(form.getTitle());
        movie.setDescription(form.getDescription());
        movie.setDurationMinutes(form.getDurationMinutes());
        movie.setReleaseDate(form.getReleaseDate());

        Set<Genre> genres = new HashSet<>();
        if (form.getGenreIds() != null) {
            genres.addAll(genreRepository.findAllById(form.getGenreIds()));
            if (genres.size() != form.getGenreIds().size()) {
                throw new IllegalArgumentException(messages.get("error.genre.unknown"));
            }
        }
        movie.setGenres(genres);

        if (form.getPoster() != null && !form.getPoster().isEmpty()) {
            String newName = fileStorage.store(form.getPoster());
            fileStorage.delete(movie.getPosterPath());
            movie.setPosterPath(newName);
        }
    }
}
