package com.dentalclinic.catalog;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** There is no deletion: old appointments need the service they were booked for, so it is switched off instead. */
@RestController
@RequestMapping("/api/admin/services")
@RequiredArgsConstructor
class ServiceAdministrationController {

    private final ServiceAdministrationService administration;

    @GetMapping
    List<ServiceAdministrationResponse> services() {
        return administration.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ServiceAdministrationResponse create(@AuthenticationPrincipal AuthenticatedUser admin,
                                         @Valid @RequestBody ServiceRequest request) {
        return administration.create(admin, request);
    }

    @PutMapping("/{id}")
    ServiceAdministrationResponse change(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable Long id,
                                         @Valid @RequestBody ServiceRequest request) {
        return administration.change(admin, id, request);
    }
}
