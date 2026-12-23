package com.dentalclinic.staff;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/doctors")
@RequiredArgsConstructor
class DoctorAdministrationController {

    private final DoctorAdministrationService administration;

    @GetMapping
    List<DoctorAccountResponse> doctors() {
        return administration.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    DoctorAccountResponse create(@AuthenticationPrincipal AuthenticatedUser admin,
                                 @Valid @RequestBody DoctorRequest request) {
        return administration.create(admin, request);
    }

    @PutMapping("/{id}/specialization")
    DoctorAccountResponse changeSpecialization(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable Long id,
                                               @Valid @RequestBody SpecializationRequest request) {
        return administration.changeSpecialization(admin, id, request.specialization());
    }

    @PutMapping("/{id}/activate")
    DoctorAccountResponse activate(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable Long id) {
        return administration.setActive(admin, id, true);
    }

    @PutMapping("/{id}/deactivate")
    DoctorAccountResponse deactivate(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable Long id) {
        return administration.setActive(admin, id, false);
    }
}
