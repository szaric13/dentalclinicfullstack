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

    private static final MessageResponse CODE_SENT =
            new MessageResponse("Ako nalog postoji, kod je poslat na telefon.");
    private static final MessageResponse LINK_SENT =
            new MessageResponse("Ako nalog postoji, link je poslat na email.");
    private static final MessageResponse PASSWORD_SET =
            new MessageResponse("Lozinka je postavljena. Sada možete da se prijavite.");

    private final LoginService loginService;
    private final SessionService sessionService;
    private final PatientAccountService patientAccounts;
    private final PasswordService passwordService;

    // --- patients

    @PostMapping("/patient/register")
    @ResponseStatus(HttpStatus.CREATED)
    MessageResponse register(@Valid @RequestBody RegistrationRequest body, HttpServletRequest http) {
        patientAccounts.register(body, http.getRemoteAddr());
        return new MessageResponse("Registracija uspešna. Proverite SMS za verifikacioni kod.");
    }

    @PostMapping("/patient/verify-phone")
    MessageResponse verifyPhone(@Valid @RequestBody AuthRequests.PhoneCode body, HttpServletRequest http) {
        patientAccounts.verifyPhone(body.phone(), body.code(), http.getRemoteAddr());
        return new MessageResponse("Telefon uspešno verifikovan.");
    }

    @PostMapping("/patient/resend-phone")
    MessageResponse resendCode(@Valid @RequestBody AuthRequests.Phone body, HttpServletRequest http) {
        patientAccounts.resendVerificationCode(body.phone(), http.getRemoteAddr());
        return CODE_SENT;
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

    @PostMapping("/patient/forgot-password-phone")
    MessageResponse forgotPasswordByPhone(@Valid @RequestBody AuthRequests.Phone body, HttpServletRequest http) {
        patientAccounts.requestPasswordReset(body.phone(), http.getRemoteAddr());
        return CODE_SENT;
    }

    @PostMapping("/patient/reset-password-phone")
    MessageResponse resetPasswordByPhone(@Valid @RequestBody AuthRequests.PhoneReset body, HttpServletRequest http) {
        patientAccounts.resetPassword(body.phone(), body.code(), body.newPassword(), http.getRemoteAddr());
        return PASSWORD_SET;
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
}
