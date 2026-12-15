package com.kinoapp.kino.dto;

import com.kinoapp.kino.entity.Screening;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ScreeningResponse(Long id, Long movieId, String movieTitle, LocalDateTime startTime,
                                String hall, int totalSeats, BigDecimal price) {

    public static ScreeningResponse from(Screening s) {
        return new ScreeningResponse(s.getId(), s.getMovie().getId(), s.getMovie().getTitle(),
                s.getStartTime(), s.getHall(), s.getTotalSeats(), s.getPrice());
    }
}
