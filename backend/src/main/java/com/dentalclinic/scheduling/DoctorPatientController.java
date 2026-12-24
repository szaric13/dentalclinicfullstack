package com.dentalclinic.scheduling;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/patients")
@RequiredArgsConstructor
class DoctorPatientController {

    private final DoctorPatientService doctorPatients;

    @GetMapping
    List<PatientResponse> patients(@AuthenticationPrincipal AuthenticatedUser user) {
        return doctorPatients.getAll(user);
    }

    @GetMapping("/{id}")
    PatientResponse patient(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return doctorPatients.get(user, id);
    }

    @PutMapping("/{id}")
    PatientResponse change(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                           @Valid @RequestBody PatientRequest request) {
        return doctorPatients.change(user, id, request);
    }
}
