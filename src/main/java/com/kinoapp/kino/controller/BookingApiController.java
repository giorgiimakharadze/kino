package com.kinoapp.kino.controller;

import com.kinoapp.kino.dto.BookingForm;
import com.kinoapp.kino.dto.BookingResponse;
import com.kinoapp.kino.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Every endpoint here needs a login (bookings hold customer emails)
@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings")
@SecurityRequirement(name = "basicAuth")
public class BookingApiController {

    private final BookingService bookingService;

    public BookingApiController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Operation(summary = "List all bookings")
    @GetMapping
    public List<BookingResponse> list() {
        return bookingService.all().stream().map(BookingResponse::from).toList();
    }

    @Operation(summary = "Get one booking by id")
    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return BookingResponse.from(bookingService.get(id));
    }

    @Operation(summary = "Book seats for a screening")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody BookingForm form) {
        return BookingResponse.from(bookingService.book(form));
    }

    @Operation(summary = "Cancel a booking")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        bookingService.delete(id);
    }
}
