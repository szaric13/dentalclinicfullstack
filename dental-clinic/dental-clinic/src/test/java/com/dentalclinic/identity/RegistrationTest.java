package com.dentalclinic.identity;

import com.dentalclinic.patient.Patient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RegistrationTest extends IdentityTest {

    private static final String PHONE = "0641112223";

    @Test
    void accountWorksOnlyAfterThePhoneIsVerified() throws Exception {
        register(PHONE, "lozinka123").andExpect(status().isCreated());
        String code = lastCode();
        loginPatient(PHONE, "lozinka123").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PHONE_NOT_VERIFIED"));
        verify(code).andExpect(status().isOk());
        loginPatient(PHONE, "lozinka123").andExpect(status().isOk());
        assertThat(auditedActions()).containsExactly("PATIENT_REGISTERED", "PHONE_VERIFIED", "LOGIN_SUCCEEDED");
    }

    @Test
    void codeIsNotStoredReadablyAndWorksOnce() throws Exception {
        register(PHONE, "lozinka123");
        String code = lastCode();
        assertThat(jdbc.queryForObject("SELECT phone_verification_code FROM patients", String.class)).startsWith("$2a$");
        verify(code).andExpect(status().isOk());
        verify(code).andExpect(status().isBadRequest());
    }

    @Test
    void codeDiesAfterFiveWrongGuesses() throws Exception {
        register(PHONE, "lozinka123");
        String code = lastCode();
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            verify(wrong).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        }
        verify(code).andExpect(status().isBadRequest());

        auth("/patient/resend-phone", "{'phone':'" + PHONE + "'}").andExpect(status().isOk());
        verify(lastCode()).andExpect(status().isOk());
    }

    @Test
    void codeExpires() throws Exception {
        register(PHONE, "lozinka123");
        String code = lastCode();
        clock.advance(Duration.ofMinutes(10));
        verify(code).andExpect(status().isBadRequest());
    }

    /** Otherwise a stranger could register a number, and its owner's code would activate the stranger's password. */
    @Test
    void unverifiedNumberCannotBeRegisteredAgain() throws Exception {
        register(PHONE, "lozinka123");
        register(PHONE, "druga-lozinka").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_VERIFIED"));
    }

    @Test
    void takenPhoneAndEmailAreRejected() throws Exception {
        Patient existing = fixtures.patient();
        register(existing.getPhone(), "lozinka123").andExpect(jsonPath("$.code").value("PHONE_TAKEN"));
        auth("/patient/register", body(PHONE, "lozinka123", existing.getEmail().toUpperCase()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @ParameterizedTest
    @CsvSource({"0641112223, kratka1, a@b.rs", "abc, lozinka123, a@b.rs", "0641112223, lozinka123, nije-email"})
    void invalidDataIsRejected(String phone, String password, String email) throws Exception {
        auth("/patient/register", body(phone, password, email)).andExpect(status().isBadRequest());
    }

    @Test
    void codesToOneNumberAreLimited() throws Exception {
        register(PHONE, "lozinka123");
        for (int i = 0; i < 4; i++) {
            auth("/patient/resend-phone", "{'phone':'" + PHONE + "'}").andExpect(status().isOk());
        }
        auth("/patient/resend-phone", "{'phone':'" + PHONE + "'}").andExpect(status().isTooManyRequests());
        clock.advance(Duration.ofHours(1));
        auth("/patient/resend-phone", "{'phone':'" + PHONE + "'}").andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions register(String phone, String password) throws Exception {
        return auth("/patient/register", body(phone, password, "nova@example.com"));
    }

    private org.springframework.test.web.servlet.ResultActions verify(String code) throws Exception {
        return auth("/patient/verify-phone", "{'phone':'" + PHONE + "','code':'" + code + "'}");
    }

    private static String body(String phone, String password, String email) {
        return "{'phone':'%s','password':'%s','firstName':'Ana','lastName':'Anić','email':'%s'}"
                .formatted(phone, password, email);
    }
}
