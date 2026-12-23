package com.dentalclinic.identity;

import com.dentalclinic.identity.SessionCookie.AccessToken;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    private final SessionCookie sessionCookie;

    // A refused refresh leaves the cookie alone: another tab may have just received a new one.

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
    ResponseEntity<AccessToken> verifyEmail(@Valid @RequestBody AuthRequests.EmailCode body, HttpServletRequest http) {
        return sessionCookie.signIn(patientAccounts.verifyEmail(body.phone(), body.password(), body.code(),
                http.getRemoteAddr()), http);
    }

    @PostMapping("/patient/resend-code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resendCode(@Valid @RequestBody AuthRequests.PatientLogin body, HttpServletRequest http) {
        patientAccounts.resendCode(body.phone(), body.password(), http.getRemoteAddr());
    }

    @PostMapping("/patient/login")
    ResponseEntity<AccessToken> loginPatient(@Valid @RequestBody AuthRequests.PatientLogin body, HttpServletRequest http) {
        return sessionCookie.signIn(loginService.loginPatient(body.phone(), body.password(), http.getRemoteAddr()), http);
    }

    @PostMapping("/patient/refresh")
    ResponseEntity<AccessToken> refreshPatient(
            @CookieValue(name = SessionCookie.NAME, defaultValue = "") String refreshToken, HttpServletRequest http) {
        return sessionCookie.signIn(sessionService.refreshPatient(refreshToken), http);
    }

    @PostMapping("/patient/forgot-password")
    MessageResponse forgotPatientPassword(@Valid @RequestBody AuthRequests.EmailAddress body, HttpServletRequest http) {
        passwordService.requestPatientReset(body.email(), http.getRemoteAddr());
        return LINK_SENT;
    }

    // --- doctors

    @PostMapping("/doctor/login")
    ResponseEntity<AccessToken> loginDoctor(@Valid @RequestBody AuthRequests.DoctorLogin body, HttpServletRequest http) {
        return sessionCookie.signIn(loginService.loginDoctor(body.email(), body.password(), http.getRemoteAddr()), http);
    }

    @PostMapping("/doctor/refresh")
    ResponseEntity<AccessToken> refreshDoctor(
            @CookieValue(name = SessionCookie.NAME, defaultValue = "") String refreshToken, HttpServletRequest http) {
        return sessionCookie.signIn(sessionService.refreshDoctor(refreshToken), http);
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
    ResponseEntity<Void> logout(@CookieValue(name = SessionCookie.NAME, defaultValue = "") String refreshToken,
                                HttpServletRequest http) {
        sessionService.close(refreshToken);
        return sessionCookie.signOut(http);
    }

    /** @param available false while codes cannot be delivered, so that nobody fills in the form for nothing */
    record RegistrationStatus(boolean available) {
    }
}
