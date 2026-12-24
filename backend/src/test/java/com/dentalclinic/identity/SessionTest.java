package com.dentalclinic.identity;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.springframework.dao.DuplicateKeyException;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.support.Fixtures;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SessionTest extends IdentityTest {

    @Test
    void accessTokenExpiresAndIsRenewedWithTheRefreshToken() throws Exception {
        Patient patient = fixtures.patient();
        var login = loginPatient(patient.getPhone(), Fixtures.PASSWORD);
        mvc.perform(bearer(get("/api/patient/profile"), accessToken(login))).andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(16));
        mvc.perform(bearer(get("/api/patient/profile"), accessToken(login))).andExpect(status().isUnauthorized());

        var refreshed = refreshPatient(refreshToken(login)).andExpect(status().isOk());
        mvc.perform(bearer(get("/api/patient/profile"), accessToken(refreshed))).andExpect(status().isOk());
    }

    @Test
    void refreshTokenIsKeptFromScriptsAndOtherSites() throws Exception {
        String login = "{\"phone\":\"%s\",\"password\":\"%s\"}".formatted(fixtures.patient().getPhone(), Fixtures.PASSWORD);
        mvc.perform(json(post("/api/auth/patient/login"), login).secure(true)).andExpect(status().isOk())
                .andExpect(cookie().httpOnly(SessionCookie.NAME, true))
                .andExpect(cookie().secure(SessionCookie.NAME, true))
                .andExpect(cookie().sameSite(SessionCookie.NAME, "Strict"))
                .andExpect(cookie().path(SessionCookie.NAME, "/api/auth"))
                .andExpect(cookie().maxAge(SessionCookie.NAME, (int) Duration.ofDays(7).toSeconds()))
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.length()").value(1));
        // Development on localhost has no HTTPS.
        mvc.perform(json(post("/api/auth/patient/login"), login)).andExpect(cookie().secure(SessionCookie.NAME, false));
    }

    @Test
    void signingOutRemovesTheCookieButARefusedRefreshDoesNot() throws Exception {
        String token = refreshToken(loginPatient(fixtures.patient().getPhone(), Fixtures.PASSWORD));
        withSession("/logout", token).andExpect(status().isNoContent()).andExpect(cookie().maxAge(SessionCookie.NAME, 0));
        refreshPatient(token).andExpect(status().isUnauthorized()).andExpect(cookie().doesNotExist(SessionCookie.NAME));
        mvc.perform(post("/api/auth/patient/refresh")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
    }

    @Test
    void forgedRoleIsRejected() throws Exception {
        String token = accessToken(loginPatient(fixtures.patient().getPhone(), Fixtures.PASSWORD));
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1])).replace("PATIENT", "ADMIN");
        String forged = parts[0] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes())
                + "." + parts[2];
        mvc.perform(bearer(get("/api/admin/doctors"), forged)).andExpect(status().isUnauthorized());
    }

    @Test
    void accessTokenContainsNoPersonalData() throws Exception {
        Patient patient = fixtures.patient();
        String payload = accessToken(loginPatient(patient.getPhone(), Fixtures.PASSWORD)).split("\\.")[1];
        assertThat(new String(Base64.getUrlDecoder().decode(payload))).doesNotContain(patient.getPhone());
    }

    @Test
    void refreshTokensAreStoredOnlyAsHashes() throws Exception {
        String token = refreshToken(loginPatient(fixtures.patient().getPhone(), Fixtures.PASSWORD));
        assertThat(jdbc.queryForObject("SELECT token FROM refresh_tokens", String.class))
                .hasSize(64).isNotEqualTo(token);
    }

    @Test
    void reusedTokenEndsAllSessions() throws Exception {
        String phone = fixtures.patient().getPhone();
        String stolen = refreshToken(loginPatient(phone, Fixtures.PASSWORD));
        String current = refreshToken(refreshPatient(stolen));
        clock.advance(Duration.ofMinutes(1));
        refreshPatient(stolen).andExpect(status().isUnauthorized());
        refreshPatient(current).andExpect(status().isUnauthorized());
        assertThat(auditedActions()).contains("SESSION_TOKEN_REUSED");
    }

    @Test
    void twoTabsRefreshingTogetherDoNotEndTheSession() throws Exception {
        String token = refreshToken(loginPatient(fixtures.patient().getPhone(), Fixtures.PASSWORD));
        Callable<org.springframework.test.web.servlet.ResultActions> refresh = () -> refreshPatient(token);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<org.springframework.test.web.servlet.ResultActions>> both = pool.invokeAll(List.of(refresh, refresh));
            int ok = 0;
            for (var result : both) {
                if (result.get().andReturn().getResponse().getStatus() == 200) {
                    ok++;
                    refreshPatient(refreshToken(result.get())).andExpect(status().isOk());
                }
            }
            assertThat(ok).isEqualTo(1);
        }
    }

    @Test
    void signedOutTokenIsUselessAndItsReuseHarmless() throws Exception {
        String phone = fixtures.patient().getPhone();
        String old = refreshToken(loginPatient(phone, Fixtures.PASSWORD));
        withSession("/logout", old).andExpect(status().isNoContent());
        withSession("/logout", "unknown").andExpect(status().isNoContent());
        String current = refreshToken(loginPatient(phone, Fixtures.PASSWORD));
        clock.advance(Duration.ofMinutes(1));
        refreshPatient(old).andExpect(status().isUnauthorized());
        refreshPatient(current).andExpect(status().isOk());
    }

    @Test
    void refreshTokenExpires() throws Exception {
        String token = refreshToken(loginPatient(fixtures.patient().getPhone(), Fixtures.PASSWORD));
        clock.advance(Duration.ofDays(7));
        refreshPatient(token).andExpect(status().isUnauthorized());
    }

    @Test
    void patientTokenCannotOpenADoctorSession() throws Exception {
        String token = refreshToken(loginPatient(fixtures.patient().getPhone(), Fixtures.PASSWORD));
        withSession("/doctor/refresh", token).andExpect(status().isUnauthorized());
    }

    @Test
    void deactivatedDoctorCanNeitherRefreshNorLogIn() throws Exception {
        Doctor doctor = fixtures.doctor();
        String token = refreshToken(loginDoctor(doctor.getEmail(), Fixtures.PASSWORD).andExpect(status().isOk()));
        mvc.perform(asAdmin(fixtures.doctor(), org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .put("/api/admin/doctors/" + doctor.getId() + "/deactivate"))).andExpect(status().isOk());
        withSession("/doctor/refresh", token).andExpect(status().isUnauthorized());
        loginDoctor(doctor.getEmail(), Fixtures.PASSWORD).andExpect(status().isForbidden());
    }

    @Test
    void repeatedWrongPasswordsAreBlockedPerAddress() throws Exception {
        String phone = fixtures.patient().getPhone();
        for (int i = 0; i < 5; i++) {
            loginPatient(phone, "pogrešna-" + i).andExpect(status().isUnauthorized());
        }
        loginPatient(phone, Fixtures.PASSWORD).andExpect(status().isTooManyRequests());
        // The owner, coming from elsewhere, is not locked out.
        mvc.perform(json(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/patient/login"),
                        "{\"phone\":\"%s\",\"password\":\"%s\"}".formatted(phone, Fixtures.PASSWORD))
                .with(request -> {
                    request.setRemoteAddr("203.0.113.7");
                    return request;
                })).andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(15));
        loginPatient(phone, Fixtures.PASSWORD).andExpect(status().isOk());
        assertThat(auditedActions()).contains("LOGIN_FAILED", "LOGIN_BLOCKED");
    }

    @Test
    void unknownAccountAndWrongPasswordLookTheSame() throws Exception {
        String unknown = loginPatient("0699999999", "x").andReturn().getResponse().getContentAsString();
        String wrong = loginPatient(fixtures.patient().getPhone(), "x").andReturn().getResponse().getContentAsString();
        assertThat(unknown).isEqualTo(wrong).contains("BAD_CREDENTIALS");
    }

    @Test
    void capitalLettersInAnEmailDoNotMatter() throws Exception {
        Doctor doctor = fixtures.doctor();
        loginDoctor(doctor.getEmail().toUpperCase(), Fixtures.PASSWORD).andExpect(status().isOk());
        assertThatThrownBy(() -> jdbc.update("UPDATE patients SET email = ? WHERE id = ?",
                fixtures.patient().getEmail().toUpperCase(), fixtures.patient().getId()))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
