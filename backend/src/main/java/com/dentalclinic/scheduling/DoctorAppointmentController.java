package com.dentalclinic.scheduling;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/appointments")
@RequiredArgsConstructor
class DoctorAppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping
    List<AppointmentResponse> myAppointments(@AuthenticationPrincipal AuthenticatedUser user) {
        return appointmentService.getForDoctor(user.id());
    }

    @PostMapping("/manual")
    @ResponseStatus(HttpStatus.CREATED)
    AppointmentResponse bookManually(@AuthenticationPrincipal AuthenticatedUser user,
                                     @Valid @RequestBody ManualAppointmentRequest request) {
        return appointmentService.bookManually(user, request);
    }

    @PutMapping("/{id}/confirm")
    AppointmentResponse confirm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return appointmentService.confirm(user, id);
    }

    @PutMapping("/{id}/no-show")
    AppointmentResponse markNoShow(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return appointmentService.markNoShow(user, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                @Valid @RequestBody(required = false) CancellationRequest request) {
        appointmentService.cancel(user, id, request == null ? null : request.reason());
    }

    @GetMapping("/{id}/history")
    List<AppointmentHistoryResponse> history(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return appointmentService.getHistory(user, id);
    }
}
