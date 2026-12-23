package com.dentalclinic.identity;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
class PasswordController {

    private final PasswordService passwordService;

    /** Ends all sessions, including the current one once its access token expires. */
    @PutMapping({"/api/patient/password", "/api/doctor/password"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void change(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody AuthRequests.PasswordChange body) {
        passwordService.change(user, body.currentPassword(), body.newPassword());
    }
}
