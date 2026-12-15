package com.kinoapp.kino.dto;

import com.kinoapp.kino.entity.Genre;
import com.kinoapp.kino.entity.Movie;

import java.time.LocalDate;
import java.util.List;

public record MovieResponse(Long id, String title, String description, int durationMinutes,
                            LocalDate releaseDate, String posterPath, List<String> genres) {

    public static MovieResponse from(Movie m) {
        return new MovieResponse(m.getId(), m.getTitle(), m.getDescription(), m.getDurationMinutes(),
                m.getReleaseDate(), m.getPosterPath(),
                m.getGenres().stream().map(Genre::getName).sorted().toList());
    }
}
