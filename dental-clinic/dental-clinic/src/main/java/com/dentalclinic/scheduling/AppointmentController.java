package com.dentalclinic.scheduling;

import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.patient.PatientService;
import com.dentalclinic.patient.Patient;
import java.util.stream.Collectors;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final PatientService patientService;

    @GetMapping("/available-slots")
    public ResponseEntity<List<LocalDateTime>> getAvailableSlots(
            @RequestParam Long doctorId,
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<LocalDateTime> slots = appointmentService.getAvailableSlots(doctorId, serviceId, date);
        return ResponseEntity.ok(slots);
    }

    @PostMapping("/appointments")
    public ResponseEntity<?> bookAppointment(@Valid @RequestBody AppointmentRequest request) {
        try {
            Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
            Appointment app = appointmentService.createAppointment(
                    userId,
                    request.getDoctorId(),
                    request.getServiceId(),
                    request.getStartDateTime(),
                    request.getPatientNotes()
            );
            AppointmentResponse resp = new AppointmentResponse(
                    app.getId(),
                    app.getDoctor().getFirstName() + " " + app.getDoctor().getLastName(),
                    app.getService().getName(),
                    app.getStartDateTime(),
                    app.getEndDateTime(),
                    app.getStatus().name(),
                    app.getDoctor().getId(),
                    app.getService().getId()
            );
            return ResponseEntity.ok(resp);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    @GetMapping("/alternative-dates")
    public ResponseEntity<List<LocalDate>> getAlternativeDates(
            @RequestParam Long doctorId,
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate) {
        return ResponseEntity.ok(appointmentService.getAlternativeDates(doctorId, serviceId, fromDate, 14));
    }

    @GetMapping("/appointments")
    public ResponseEntity<List<AppointmentResponse>> getMyAppointments() {
        Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
        Patient patient = patientService.getById(userId);
        List<Appointment> apps = appointmentService.getAppointmentsForPatient(patient);
        List<AppointmentResponse> responses = apps.stream()
                .map(a -> new AppointmentResponse(
                        a.getId(),
                        a.getDoctor().getFirstName() + " " + a.getDoctor().getLastName(),
                        a.getService().getName(),
                        a.getStartDateTime(),
                        a.getEndDateTime(),
                        a.getStatus().name(),
                        a.getDoctor().getId(),
                        a.getService().getId()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @DeleteMapping("/appointments/{id}")
    public ResponseEntity<?> cancelAppointment(@PathVariable Long id) {
        try {
            Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
            appointmentService.cancelAppointmentByPatient(userId, id);
            return ResponseEntity.ok("Termin otkazan");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    @PutMapping("/appointments/{id}/reschedule")
    public ResponseEntity<?> rescheduleAppointment(@PathVariable Long id, @RequestBody RescheduleRequest request) {
        Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
        appointmentService.rescheduleAppointment(userId, id, request.getNewStartDateTime());
        return ResponseEntity.ok("Termin pomeren. Doktor mora ponovo da potvrdi.");
    }
}
