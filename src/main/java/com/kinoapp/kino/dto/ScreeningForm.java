package com.kinoapp.kino.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class ScreeningForm {

    @NotNull(message = "{validation.screening.movie.required}")
    private Long movieId;

    @NotNull(message = "{validation.screening.startTime.required}")
    @Future(message = "{validation.screening.startTime.future}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;

    @NotBlank(message = "{validation.screening.hall.required}")
    @Size(max = 255, message = "{validation.screening.hall.size}")
    private String hall;

    @Min(value = 1, message = "{validation.screening.seats.min}")
    @Max(value = 500, message = "{validation.screening.seats.max}")
    private int totalSeats;

    @NotNull(message = "{validation.screening.price.required}")
    @DecimalMin(value = "0.01", message = "{validation.screening.price.positive}")
    private BigDecimal price;
}
