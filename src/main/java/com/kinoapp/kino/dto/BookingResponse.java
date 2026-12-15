package com.kinoapp.kino.dto;

import com.kinoapp.kino.entity.Booking;

import java.time.LocalDateTime;

public record BookingResponse(Long id, Long screeningId, String customerName, String customerEmail,
                              int seats, LocalDateTime bookedAt) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getScreening().getId(), b.getCustomerName(),
                b.getCustomerEmail(), b.getSeats(), b.getBookedAt());
    }
}
