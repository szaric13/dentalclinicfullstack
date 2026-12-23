package com.dentalclinic.identity;

import com.dentalclinic.patient.Patient;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RegistrationTest extends IdentityTest {

    private static final String PHONE = "0641112223";
    private static final String EMAIL = "nova@example.com";
    private static final String PASSWORD = "lozinka123";

    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void accountWorksOnlyAfterTheEmailIsVerified() throws Exception {
        register(PHONE, PASSWORD, EMAIL).andExpect(status().isCreated());
        assertThat(jdbc.queryForObject("SELECT recipient FROM notifications", String.class)).isEqualTo(EMAIL);
        loginPatient(PHONE, PASSWORD).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));

        String session = accessToken(verify(PASSWORD, lastCode()).andExpect(status().isOk()));

        mvc.perform(bearer(get("/api/patient/profile"), session)).andExpect(jsonPath("$.email").value(EMAIL));
        loginPatient(PHONE, PASSWORD).andExpect(status().isOk());
        assertThat(auditedActions()).containsExactly("PATIENT_REGISTERED", "EMAIL_VERIFIED", "LOGIN_SUCCEEDED",
                "LOGIN_SUCCEEDED");
    }

    @Test
    void codeIsNotStoredReadablyAndWorksOnce() throws Exception {
        register(PHONE, PASSWORD, EMAIL);
        String code = lastCode();
        assertThat(jdbc.queryForObject("SELECT phone_verification_code FROM patients", String.class)).startsWith("$2a$");
        verify(PASSWORD, code).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT phone_verification_code FROM patients", String.class)).isNull();
    }

    @Test
    void codeDiesAfterFiveWrongGuesses() throws Exception {
        register(PHONE, PASSWORD, EMAIL);
        String code = lastCode();
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            verify(PASSWORD, wrong).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        }
        verify(PASSWORD, code).andExpect(status().isBadRequest());

        resend(PASSWORD).andExpect(status().isNoContent());
        verify(PASSWORD, lastCode()).andExpect(status().isOk());
    }

    @Test
    void codeExpires() throws Exception {
        register(PHONE, PASSWORD, EMAIL);
        String code = lastCode();
        clock.advance(Duration.ofMinutes(10));
        verify(PASSWORD, code).andExpect(status().isBadRequest());
    }

    @Test
    void mistypedAddressCanBeCorrected() throws Exception {
        register(PHONE, PASSWORD, "pogresna@example.com");
        String first = lastCode();
        register(PHONE, PASSWORD, EMAIL).andExpect(status().isCreated());
        verify(PASSWORD, first).andExpect(status().isBadRequest());
        verify(PASSWORD, lastCode()).andExpect(status().isOk());
        // So can a mistyped phone, although the address is already written down with the wrong one.
        register("0642220000", PASSWORD, "treca@example.com").andExpect(status().isCreated());
        register("0642220001", PASSWORD, "treca@example.com").andExpect(status().isCreated());
        assertThat(jdbc.queryForList("SELECT phone FROM patients WHERE email = 'treca@example.com'", String.class))
                .containsExactly("0642220001");
    }

    /** Otherwise the owner's code would activate a password that a stranger chose for the owner's address. */
    @Test
    void codeIsWorthlessWithoutTheMatchingPassword() throws Exception {
        register(PHONE, "lozinka-stranca", EMAIL);
        verify(PASSWORD, lastCode()).andExpect(status().isUnauthorized());
        resend(PASSWORD).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT email_verified FROM patients", Boolean.class)).isFalse();
    }

    @Test
    void finishedAccountsCannotBeRegisteredAgain() throws Exception {
        Patient existing = fixtures.patient();
        register(existing.getPhone(), PASSWORD, EMAIL).andExpect(jsonPath("$.code").value("PHONE_TAKEN"));
        register(PHONE, PASSWORD, existing.getEmail().toUpperCase()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    /** Knowing the number of somebody who called the clinic must not open their appointments. */
    @Test
    void patientsOfTheClinicNeedTheAddressTheClinicKnows() throws Exception {
        Patient known = walkIn("0650001112", "petar@example.com");
        Patient unknown = walkIn("0650001113", null);
        register(known.getPhone(), PASSWORD, "stranac@example.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_VERIFIED"));
        register(unknown.getPhone(), PASSWORD, "stranac@example.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACCOUNT_WITHOUT_EMAIL"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notifications", Integer.class)).isZero();
    }

    @Test
    void accountsVerifiedByPhoneKeepWorking() throws Exception {
        fixtures.save(Patient.builder().phone(PHONE).password(passwordEncoder.encode(PASSWORD)).firstName("Ana")
                .lastName("A").active(true).deleted(false).phoneVerified(true).emailVerified(false).build());
        loginPatient(PHONE, PASSWORD).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"0641112223, kratka1, a@b.rs", "abc, lozinka123, a@b.rs", "0641112223, lozinka123, nije-email"})
    void invalidDataIsRejected(String phone, String password, String email) throws Exception {
        register(phone, password, email).andExpect(status().isBadRequest());
    }

    @Test
    void codesToOneAddressAreLimited() throws Exception {
        register(PHONE, PASSWORD, EMAIL);
        for (int i = 0; i < 4; i++) {
            resend(PASSWORD).andExpect(status().isNoContent());
        }
        resend(PASSWORD).andExpect(status().isTooManyRequests());
        clock.advance(Duration.ofHours(1));
        resend(PASSWORD).andExpect(status().isNoContent());
    }

    private Patient walkIn(String phone, String email) {
        return fixtures.save(Patient.builder().phone(phone).email(email).password("").firstName("Petar").lastName("P")
                .active(true).deleted(false).phoneVerified(false).emailVerified(false).build());
    }

    private ResultActions register(String phone, String password, String email) throws Exception {
        return auth("/patient/register", "{'phone':'%s','password':'%s','firstName':'Ana','lastName':'Anić','email':'%s'}"
                .formatted(phone, password, email));
    }

    private ResultActions verify(String password, String code) throws Exception {
        return auth("/patient/verify-email", "{'phone':'%s','password':'%s','code':'%s'}".formatted(PHONE, password, code));
    }

    private ResultActions resend(String password) throws Exception {
        return auth("/patient/resend-code", "{'phone':'%s','password':'%s'}".formatted(PHONE, password));
    }
}
