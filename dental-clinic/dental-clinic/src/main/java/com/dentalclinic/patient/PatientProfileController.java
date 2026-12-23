package com.dentalclinic.patient;

import com.dentalclinic.shared.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/patient/profile")
@RequiredArgsConstructor
class PatientProfileController {

    private final PatientService patientService;

    @GetMapping
    PatientProfileResponse profile(@AuthenticationPrincipal AuthenticatedUser user) {
        return PatientProfileResponse.from(patientService.getById(user.id()));
    }
}
