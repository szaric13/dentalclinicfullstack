package com.dentalclinic.staff;

import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.scheduling.Appointment;
import com.dentalclinic.scheduling.AppointmentResponse;
import com.dentalclinic.scheduling.AppointmentService;
import com.dentalclinic.scheduling.DoctorWorkingHoursRequest;
import com.dentalclinic.scheduling.DoctorWorkingHoursService;
import com.dentalclinic.scheduling.ManualAppointmentRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
public class DoctorAppointmentController {

    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final DoctorWorkingHoursService workingHoursService;

    @GetMapping("/appointments")
    public ResponseEntity<List<AppointmentResponse>> getMyAppointments() {
        Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
        Doctor doctor = doctorService.getActive(userId);
        List<Appointment> apps = appointmentService.getAppointmentsForDoctor(doctor);
        List<AppointmentResponse> responses = apps.stream()
                .map(a -> new AppointmentResponse(
                        a.getId(),
                        a.getPatient().getFirstName() + " " + a.getPatient().getLastName(),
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
    public ResponseEntity<?> cancelAppointment(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
            String reason = body.getOrDefault("reason", "");
            appointmentService.cancelAppointmentByDoctor(userId, id, reason);
            return ResponseEntity.ok("Termin otkazan");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/appointments/{id}/confirm")
    public ResponseEntity<String> confirmAppointment(@PathVariable Long id) {
        try {
            Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
            appointmentService.confirmAppointmentByDoctor(userId, id);
            return ResponseEntity.ok("Termin potvrđen");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/appointments/manual")
    public ResponseEntity<?> createManualAppointment(@RequestBody ManualAppointmentRequest request) {
        try {
            Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
            Appointment app = appointmentService.createManualAppointment(userId, request);
            AppointmentResponse resp = new AppointmentResponse(
                    app.getId(),
                    app.getPatient().getFirstName() + " " + app.getPatient().getLastName(),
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

    @PutMapping("/working-hours")
    public ResponseEntity<String> updateWorkingHours(@RequestBody DoctorWorkingHoursRequest request) {
        try {
            Long userId = ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).id();
            request.setDoctorId(userId);
            workingHoursService.saveOrUpdate(request);
            return ResponseEntity.ok("Radno vreme ažurirano.");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
