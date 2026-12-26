package com.kinoapp.kino.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

// Bound from the multipart movie form via @ModelAttribute
@Getter
@Setter
public class MovieForm {

    @NotBlank(message = "{validation.movie.title.required}")
    @Size(max = 200, message = "{validation.movie.title.size}")
    private String title;

    @Size(max = 2000, message = "{validation.movie.description.size}")
    private String description;

    @Min(value = 1, message = "{validation.movie.duration.min}")
    @Max(value = 600, message = "{validation.movie.duration.max}")
    private int durationMinutes;

    @NotNull(message = "{validation.movie.releaseDate.required}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate releaseDate;

    // IDs of the selected genres
    private Set<Long> genreIds = new HashSet<>();

    // Optional poster image (multipart pages only, not part of the JSON API)
    @JsonIgnore
    private MultipartFile poster;
}
