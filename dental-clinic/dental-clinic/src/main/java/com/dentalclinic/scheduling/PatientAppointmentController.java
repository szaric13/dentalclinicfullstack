package com.dentalclinic.scheduling;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
class PatientAppointmentController {

    private final AppointmentService appointmentService;
    private final AvailabilityService availabilityService;

    @GetMapping("/available-slots")
    List<LocalDateTime> availableSlots(@RequestParam Long doctorId, @RequestParam Long serviceId,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return availabilityService.getAvailableSlots(doctorId, serviceId, date);
    }

    @GetMapping("/alternative-dates")
    List<LocalDate> alternativeDates(@RequestParam Long doctorId, @RequestParam Long serviceId,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate) {
        return availabilityService.getAlternativeDates(doctorId, serviceId, fromDate);
    }

    @GetMapping("/appointments")
    List<AppointmentResponse> myAppointments(@AuthenticationPrincipal AuthenticatedUser user) {
        return appointmentService.getForPatient(user.id());
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    AppointmentResponse book(@AuthenticationPrincipal AuthenticatedUser user,
                             @Valid @RequestBody AppointmentRequest request) {
        return appointmentService.book(user, request);
    }

    @PutMapping("/appointments/{id}/reschedule")
    AppointmentResponse reschedule(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                   @Valid @RequestBody RescheduleRequest request) {
        return appointmentService.reschedule(user, id, request.newStartDateTime());
    }

    @DeleteMapping("/appointments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        appointmentService.cancel(user, id, null);
    }

    @GetMapping("/appointments/{id}/history")
    List<AppointmentHistoryResponse> history(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return appointmentService.getHistory(user, id);
    }
}
