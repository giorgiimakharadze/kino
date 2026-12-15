package com.kinoapp.kino.controller;

import com.kinoapp.kino.dto.ScreeningForm;
import com.kinoapp.kino.dto.ScreeningResponse;
import com.kinoapp.kino.service.ScreeningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/screenings")
@Tag(name = "Screenings")
public class ScreeningApiController {

    private final ScreeningService screeningService;

    public ScreeningApiController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    @Operation(summary = "List all screenings")
    @GetMapping
    public List<ScreeningResponse> list() {
        return screeningService.all().stream().map(ScreeningResponse::from).toList();
    }

    @Operation(summary = "Get one screening by id")
    @GetMapping("/{id}")
    public ScreeningResponse get(@PathVariable Long id) {
        return ScreeningResponse.from(screeningService.get(id));
    }

    @Operation(summary = "Create a screening", security = @SecurityRequirement(name = "basicAuth"))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScreeningResponse create(@Valid @RequestBody ScreeningForm form) {
        return ScreeningResponse.from(screeningService.create(form));
    }

    @Operation(summary = "Update a screening", security = @SecurityRequirement(name = "basicAuth"))
    @PutMapping("/{id}")
    public ScreeningResponse update(@PathVariable Long id, @Valid @RequestBody ScreeningForm form) {
        return ScreeningResponse.from(screeningService.update(id, form));
    }

    @Operation(summary = "Delete a screening (409 if it has bookings)", security = @SecurityRequirement(name = "basicAuth"))
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        screeningService.delete(id);
    }
}
