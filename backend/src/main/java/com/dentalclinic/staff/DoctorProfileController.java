package com.dentalclinic.staff;

import com.dentalclinic.shared.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doctor/profile")
@RequiredArgsConstructor
class DoctorProfileController {

    private final DoctorService doctorService;

    @GetMapping
    DoctorResponse profile(@AuthenticationPrincipal AuthenticatedUser user) {
        return DoctorResponse.from(doctorService.getActive(user.id()));
    }
}
