package com.kinoapp.kino.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BookingForm {

    @NotNull(message = "{validation.booking.screening.required}")
    private Long screeningId;

    @NotBlank(message = "{validation.booking.name.required}")
    @Size(max = 100, message = "{validation.booking.name.size}")
    private String customerName;

    @NotBlank(message = "{validation.booking.email.required}")
    @Email(message = "{validation.booking.email.invalid}")
    @Size(max = 255, message = "{validation.booking.email.size}")
    private String customerEmail;

    @Min(value = 1, message = "{validation.booking.seats.min}")
    @Max(value = 10, message = "{validation.booking.seats.max}")
    private int seats;
}
