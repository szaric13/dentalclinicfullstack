package com.dentalclinic.identity;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PasswordTest extends IdentityTest {

    private static final String NEW_PASSWORD = "sasvim-nova-1";

    @Autowired private IdentityMaintenance maintenance;

    @Test
    void emailLinkSetsANewPasswordOnceAndEndsOldSessions() throws Exception {
        Patient patient = fixtures.patient();
        String session = refreshToken(loginPatient(patient.getPhone(), Fixtures.PASSWORD));
        auth("/patient/forgot-password", "{'email':'" + patient.getEmail() + "'}").andExpect(status().isOk());
        String token = lastResetToken();
        assertThat(jdbc.queryForObject("SELECT token FROM password_reset_tokens", String.class)).isNotEqualTo(token);

        resetByLink(token, "kratka").andExpect(status().isBadRequest());
        resetByLink(token, NEW_PASSWORD).andExpect(status().isOk());
        resetByLink(token, "jos-jedna-2").andExpect(status().isBadRequest());

        refreshPatient(session).andExpect(status().isUnauthorized());
        loginPatient(patient.getPhone(), Fixtures.PASSWORD).andExpect(status().isUnauthorized());
        loginPatient(patient.getPhone(), NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void emailLinkExpires() throws Exception {
        auth("/patient/forgot-password", "{'email':'" + fixtures.patient().getEmail() + "'}");
        clock.advance(Duration.ofHours(1));
        resetByLink(lastResetToken(), NEW_PASSWORD).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_LINK"));
    }

    @Test
    void forgotPasswordDoesNotRevealWhoHasAnAccount() throws Exception {
        Patient patient = fixtures.patient();
        for (String[] pair : new String[][]{
                {"/patient/forgot-password", "{'email':'%s'}", patient.getEmail(), "niko@example.com"},
                {"/patient/forgot-password-phone", "{'phone':'%s'}", patient.getPhone(), "0699999999"},
                {"/doctor/forgot-password", "{'email':'%s'}", fixtures.doctor().getEmail(), "niko2@example.com"}}) {
            String known = auth(pair[0], pair[1].formatted(pair[2])).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            auth(pair[0], pair[1].formatted(pair[3])).andExpect(status().isOk()).andExpect(content().json(known));
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notifications", Integer.class)).isEqualTo(3);
    }

    /** The audit guessed a reset code after 50 wrong attempts. */
    @Test
    void phoneCodeCannotBeGuessed() throws Exception {
        String phone = fixtures.patient().getPhone();
        auth("/patient/forgot-password-phone", "{'phone':'" + phone + "'}");
        String code = lastCode();
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            resetByPhone(phone, wrong).andExpect(status().isBadRequest());
        }
        resetByPhone(phone, code).andExpect(status().isBadRequest());
        loginPatient(phone, Fixtures.PASSWORD).andExpect(status().isOk());
    }

    @Test
    void walkInPatientGetsAnAccountByProvingThePhone() throws Exception {
        String phone = "0650001112";
        fixtures.save(Patient.builder().phone(phone).password("").firstName("Petar").lastName("P")
                .active(true).deleted(false).phoneVerified(false).emailVerified(false).build());
        loginPatient(phone, "temp123").andExpect(status().isUnauthorized());
        auth("/patient/forgot-password-phone", "{'phone':'" + phone + "'}");
        resetByPhone(phone, lastCode()).andExpect(status().isOk());
        loginPatient(phone, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void doctorsCanResetAndChangeTheirPassword() throws Exception {
        Doctor doctor = fixtures.doctor();
        auth("/doctor/forgot-password", "{'email':'" + doctor.getEmail() + "'}");
        resetByLink(lastResetToken(), NEW_PASSWORD).andExpect(status().isOk());
        String session = refreshToken(loginDoctor(doctor.getEmail(), NEW_PASSWORD).andExpect(status().isOk()));

        change(doctor, "pogrešna", "treca-lozinka").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        change(doctor, NEW_PASSWORD, "treca-lozinka").andExpect(status().isNoContent());
        loginDoctor(doctor.getEmail(), "treca-lozinka").andExpect(status().isOk());
        auth("/doctor/refresh", "{'refreshToken':'" + session + "'}").andExpect(status().isUnauthorized());
        assertThat(auditedActions()).contains("PASSWORD_RESET", "PASSWORD_CHANGED");
    }

    @Test
    void passwordBeyondTheBcryptLimitIsRejectedNotTruncated() throws Exception {
        change(fixtures.doctor(), Fixtures.PASSWORD, "ž".repeat(37)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_TOO_LONG"));
    }

    @Test
    void startupDoesNotGiveDoctorsAKnownPassword() throws Exception {
        Doctor doctor = fixtures.save(Doctor.builder().firstName("Novi").lastName("Doktor").email("novi@example.com")
                .password("$2a$10$placeholder").active(true).deleted(false).build());
        maintenance.checkDoctorAccounts();
        loginDoctor(doctor.getEmail(), "doktor123").andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions change(Doctor doctor, String current, String next)
            throws Exception {
        return mvc.perform(as(doctor, json(put("/api/doctor/password"),
                "{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next))));
    }

    private org.springframework.test.web.servlet.ResultActions resetByLink(String token, String password) throws Exception {
        return auth("/reset-password", "{'token':'%s','newPassword':'%s'}".formatted(token, password));
    }

    private org.springframework.test.web.servlet.ResultActions resetByPhone(String phone, String code) throws Exception {
        return auth("/patient/reset-password-phone",
                "{'phone':'%s','code':'%s','newPassword':'%s'}".formatted(phone, code, NEW_PASSWORD));
    }
}
