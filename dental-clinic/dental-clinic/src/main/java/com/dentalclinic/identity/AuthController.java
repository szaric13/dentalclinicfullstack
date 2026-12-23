package com.dentalclinic.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
class AuthController {

    private static final MessageResponse LINK_SENT =
            new MessageResponse("Ako nalog postoji, link je poslat na email.");
    private static final MessageResponse PASSWORD_SET =
            new MessageResponse("Lozinka je postavljena. Sada možete da se prijavite.");

    private final LoginService loginService;
    private final SessionService sessionService;
    private final PatientAccountService patientAccounts;
    private final PasswordService passwordService;

    // --- patients

    @GetMapping("/patient/registration")
    RegistrationStatus registration() {
        return new RegistrationStatus(patientAccounts.isRegistrationAvailable());
    }

    @PostMapping("/patient/register")
    @ResponseStatus(HttpStatus.CREATED)
    MessageResponse register(@Valid @RequestBody RegistrationRequest body, HttpServletRequest http) {
        patientAccounts.register(body, http.getRemoteAddr());
        return new MessageResponse("Poslali smo kod na email.");
    }

    /** Finishes the registration and signs the patient in. */
    @PostMapping("/patient/verify-email")
    TokenPair verifyEmail(@Valid @RequestBody AuthRequests.EmailCode body, HttpServletRequest http) {
        return patientAccounts.verifyEmail(body.phone(), body.password(), body.code(), http.getRemoteAddr());
    }

    @PostMapping("/patient/resend-code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resendCode(@Valid @RequestBody AuthRequests.PatientLogin body, HttpServletRequest http) {
        patientAccounts.resendCode(body.phone(), body.password(), http.getRemoteAddr());
    }

    @PostMapping("/patient/login")
    TokenPair loginPatient(@Valid @RequestBody AuthRequests.PatientLogin body, HttpServletRequest http) {
        return loginService.loginPatient(body.phone(), body.password(), http.getRemoteAddr());
    }

    @PostMapping("/patient/refresh")
    TokenPair refreshPatient(@Valid @RequestBody AuthRequests.Refresh body) {
        return sessionService.refreshPatient(body.refreshToken());
    }

    @PostMapping("/patient/forgot-password")
    MessageResponse forgotPatientPassword(@Valid @RequestBody AuthRequests.EmailAddress body, HttpServletRequest http) {
        passwordService.requestPatientReset(body.email(), http.getRemoteAddr());
        return LINK_SENT;
    }

    // --- doctors

    @PostMapping("/doctor/login")
    TokenPair loginDoctor(@Valid @RequestBody AuthRequests.DoctorLogin body, HttpServletRequest http) {
        return loginService.loginDoctor(body.email(), body.password(), http.getRemoteAddr());
    }

    @PostMapping("/doctor/refresh")
    TokenPair refreshDoctor(@Valid @RequestBody AuthRequests.Refresh body) {
        return sessionService.refreshDoctor(body.refreshToken());
    }

    @PostMapping("/doctor/forgot-password")
    MessageResponse forgotDoctorPassword(@Valid @RequestBody AuthRequests.EmailAddress body, HttpServletRequest http) {
        passwordService.requestDoctorReset(body.email(), http.getRemoteAddr());
        return LINK_SENT;
    }

    // --- both

    /** The token identifies the account, so one endpoint serves patients and doctors; the first path is older. */
    @PostMapping({"/patient/reset-password", "/reset-password"})
    MessageResponse resetPassword(@Valid @RequestBody AuthRequests.LinkReset body, HttpServletRequest http) {
        passwordService.reset(body.token(), body.newPassword(), http.getRemoteAddr());
        return PASSWORD_SET;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody AuthRequests.Refresh body) {
        sessionService.close(body.refreshToken());
    }

    /** @param available false while codes cannot be delivered, so that nobody fills in the form for nothing */
    record RegistrationStatus(boolean available) {
    }
}
