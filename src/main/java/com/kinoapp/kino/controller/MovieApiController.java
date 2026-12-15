package com.kinoapp.kino.controller;

import com.kinoapp.kino.dto.MovieForm;
import com.kinoapp.kino.dto.MovieResponse;
import com.kinoapp.kino.service.MovieService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
@Tag(name = "Movies")
public class MovieApiController {

    private final MovieService movieService;

    public MovieApiController(MovieService movieService) {
        this.movieService = movieService;
    }

    @Operation(summary = "List movies, optionally filtered by title and genre name")
    @GetMapping
    public List<MovieResponse> list(@RequestParam(defaultValue = "") String title,
                                    @RequestParam(defaultValue = "") String genre) {
        // shortcut: one page of up to 1000 movies, no paging params; add them if the catalogue grows
        return movieService.search(title, genre, PageRequest.of(0, 1000)).map(MovieResponse::from).getContent();
    }

    @Operation(summary = "Get one movie by id")
    @GetMapping("/{id}")
    public MovieResponse get(@PathVariable Long id) {
        return MovieResponse.from(movieService.get(id));
    }

    @Operation(summary = "Create a movie", security = @SecurityRequirement(name = "basicAuth"))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovieResponse create(@Valid @RequestBody MovieForm form) {
        return MovieResponse.from(movieService.create(form));
    }

    @Operation(summary = "Update a movie", security = @SecurityRequirement(name = "basicAuth"))
    @PutMapping("/{id}")
    public MovieResponse update(@PathVariable Long id, @Valid @RequestBody MovieForm form) {
        return MovieResponse.from(movieService.update(id, form));
    }

    @Operation(summary = "Delete a movie (409 if it has bookings)", security = @SecurityRequirement(name = "basicAuth"))
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        movieService.delete(id);
    }
}
