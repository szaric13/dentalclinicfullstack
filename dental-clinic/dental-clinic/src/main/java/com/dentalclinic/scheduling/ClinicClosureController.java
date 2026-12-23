package com.dentalclinic.scheduling;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Holidays and other periods in which nobody can be booked. */
@RestController
@RequestMapping("/api/admin/closures")
@RequiredArgsConstructor
class ClinicClosureController {

    private final TimeOffService timeOffService;

    @GetMapping
    List<TimeOffResponse> closures() {
        return timeOffService.getUpcoming(null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TimeOffResponse add(@Valid @RequestBody TimeOffRequest request) {
        return timeOffService.add(null, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable Long id) {
        timeOffService.remove(null, id);
    }
}
